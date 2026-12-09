"""After a restart (each deploy), an overdue check runs soon instead of a full interval later.

Pure decision (catch_up_due) plus the start-up step of the scheduler with fake sources, a fake sleep and a
fake job, so nothing here talks to bb.org.bd or waits.
"""
from datetime import datetime, timedelta, timezone
from types import SimpleNamespace
from zoneinfo import ZoneInfo

import pytest

from backend.app.workers import scheduler as sched
from backend.app.workers.scheduler import POLL, ScheduledMonitoringService, catch_up_due

DHAKA = ZoneInfo("Asia/Dhaka")
CFG = SimpleNamespace(
    MONITOR_TIMEZONE="Asia/Dhaka", MONITOR_WINDOW_START=9, MONITOR_WINDOW_END=19,
    POLL_INTERVAL_WORKDAY_MINUTES=60, POLL_INTERVAL_WEEKEND_MINUTES=60,
)


def _dhaka(y, m, d, hh, mm):
    return datetime(y, m, d, hh, mm, tzinfo=DHAKA)


# Wednesday 9 Dec 2026, 15:30 Dhaka (09:30 UTC): the day three deploys left a two-hour gap.
NOW = _dhaka(2026, 12, 9, 15, 30)


def test_overdue_in_window_catches_up():
    last = (NOW - timedelta(hours=2)).astimezone(timezone.utc).replace(tzinfo=None)  # naive UTC, as SQLite gives it
    assert catch_up_due(NOW, last, cfg=CFG) is True


def test_recent_check_waits_for_the_schedule():
    assert catch_up_due(NOW, NOW - timedelta(minutes=20), cfg=CFG) is False
    assert catch_up_due(NOW, NOW - timedelta(minutes=60), cfg=CFG) is True  # exactly one interval: due


def test_outside_the_window_never_catches_up():
    assert catch_up_due(_dhaka(2026, 12, 9, 20, 0), NOW - timedelta(hours=5), cfg=CFG) is False
    assert catch_up_due(_dhaka(2026, 12, 9, 8, 59), NOW - timedelta(hours=20), cfg=CFG) is False


def test_backing_off_never_catches_up():
    assert catch_up_due(NOW, NOW - timedelta(hours=3), in_backoff=True, cfg=CFG) is False


def test_never_checked_catches_up():
    assert catch_up_due(NOW, None, cfg=CFG) is True


def test_weekend_uses_the_weekend_interval():
    cfg = SimpleNamespace(**{**vars(CFG), "POLL_INTERVAL_WORKDAY_MINUTES": 10, "POLL_INTERVAL_WEEKEND_MINUTES": 60})
    friday = _dhaka(2026, 12, 11, 12, 0)
    assert catch_up_due(friday, friday - timedelta(minutes=30), cfg=cfg) is False
    wednesday = _dhaka(2026, 12, 9, 12, 0)
    assert catch_up_due(wednesday, wednesday - timedelta(minutes=30), cfg=cfg) is True


# ---------------------------------------------------------------------------
# Start-up step
# ---------------------------------------------------------------------------
def _service(monkeypatch, sources, now=NOW):
    svc = ScheduledMonitoringService(clock=lambda: now.astimezone(timezone.utc))
    jobs, sleeps = [], []

    async def fake_sources():
        return sources

    async def fake_job(kind):
        jobs.append(kind)

    async def fake_sleep(seconds):
        sleeps.append(seconds)

    monkeypatch.setattr(svc, "_active_sources", fake_sources)
    monkeypatch.setattr(svc, "run_job", fake_job)
    svc._sleep = fake_sleep
    for key, value in vars(CFG).items():
        monkeypatch.setattr(sched.settings, key, value)
    return svc, jobs, sleeps


def _source(last_checked, retry_after=None):
    config = {"retry_after": retry_after.isoformat()} if retry_after else {}
    return SimpleNamespace(last_checked_at=last_checked, last_attempted_run_at=None, config=config)


@pytest.mark.asyncio
async def test_restart_with_overdue_check_polls_after_a_short_wait(monkeypatch):
    svc, jobs, sleeps = _service(monkeypatch, [_source(NOW - timedelta(hours=2))])
    await svc._catch_up_after_restart()
    assert sleeps == [sched.CATCH_UP_DELAY_SECONDS]
    assert jobs == [POLL]


@pytest.mark.asyncio
async def test_restart_after_a_recent_check_does_nothing(monkeypatch):
    svc, jobs, sleeps = _service(monkeypatch, [_source(NOW - timedelta(minutes=15))])
    await svc._catch_up_after_restart()
    assert jobs == [] and sleeps == []


@pytest.mark.asyncio
async def test_restart_while_backing_off_does_nothing(monkeypatch):
    src = _source(NOW - timedelta(hours=2), retry_after=NOW + timedelta(minutes=30))
    svc, jobs, sleeps = _service(monkeypatch, [src])
    await svc._catch_up_after_restart()
    assert jobs == []


@pytest.mark.asyncio
async def test_restart_outside_the_window_does_nothing(monkeypatch):
    late = _dhaka(2026, 12, 9, 21, 0)
    svc, jobs, sleeps = _service(monkeypatch, [_source(late - timedelta(hours=4))], now=late)
    await svc._catch_up_after_restart()
    assert jobs == []


@pytest.mark.asyncio
async def test_no_active_sources_does_nothing(monkeypatch):
    svc, jobs, sleeps = _service(monkeypatch, [])
    await svc._catch_up_after_restart()
    assert jobs == []


@pytest.mark.asyncio
async def test_a_failing_catch_up_does_not_stop_the_scheduler(monkeypatch):
    svc, jobs, sleeps = _service(monkeypatch, [_source(NOW - timedelta(hours=2))])

    async def broken_job(kind):
        raise RuntimeError("site down")

    monkeypatch.setattr(svc, "run_job", broken_job)
    await svc._catch_up_after_restart()  # logs, does not raise
