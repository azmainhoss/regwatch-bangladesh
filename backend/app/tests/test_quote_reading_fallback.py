"""The second reading falls back to Flash-Lite when its main model is out of quota or busy, and says when it waits."""
import asyncio

from backend.app.core.config import settings
from backend.app.modules.claims import reading as R
from backend.app.modules.claims import reading_jobs as J
from backend.app.modules.extraction import vision
from backend.app.modules.extraction.vision import VisionResult


def _run(replies, monkeypatch):
    asked = []

    async def fake(images, prompt, schema, model=None, **kw):
        asked.append(model)
        return replies[model]

    monkeypatch.setattr(vision, "read_images_json", fake)
    result = asyncio.run(R.send_images([b"png"], settings.QUOTE_CHECK_MODEL))
    return result, asked


OK = VisionResult(success=True, data={"crops": []}, model=settings.QUOTE_FALLBACK_MODEL)
RESTING = VisionResult(success=False, error="daily limit reached", transient=True, quota_exhausted=True, not_sent=True)
BUSY = VisionResult(success=False, error="HTTP 503", transient=True)


def test_out_of_quota_goes_to_fallback(monkeypatch):
    result, asked = _run({settings.QUOTE_CHECK_MODEL: RESTING, settings.QUOTE_FALLBACK_MODEL: OK}, monkeypatch)
    assert asked == [settings.QUOTE_CHECK_MODEL, settings.QUOTE_FALLBACK_MODEL]
    assert result.success and result.model == settings.QUOTE_FALLBACK_MODEL


def test_busy_goes_to_fallback(monkeypatch):
    result, asked = _run({settings.QUOTE_CHECK_MODEL: BUSY, settings.QUOTE_FALLBACK_MODEL: OK}, monkeypatch)
    assert asked == [settings.QUOTE_CHECK_MODEL, settings.QUOTE_FALLBACK_MODEL] and result.success


def test_both_resting_keeps_the_first_answer(monkeypatch):
    result, _ = _run({settings.QUOTE_CHECK_MODEL: RESTING, settings.QUOTE_FALLBACK_MODEL: RESTING}, monkeypatch)
    assert result is RESTING


def test_dead_key_and_success_do_not_fall_back(monkeypatch):
    dead = VisionResult(success=False, error="key", transient=True, key_dead=True)
    for first in (dead, OK):
        _, asked = _run({settings.QUOTE_CHECK_MODEL: first, settings.QUOTE_FALLBACK_MODEL: OK}, monkeypatch)
        assert asked == [settings.QUOTE_CHECK_MODEL]


def test_waiting_is_logged_once_per_reason(monkeypatch):
    lines = []

    class Recorder:
        def warning(self, msg):
            lines.append(msg)

    monkeypatch.setattr(J, "logger", Recorder())
    J._last_wait_log.update(at=0.0, why=None)
    J._log_waiting({"out_of_quota": True, "checked": 0}, 10)
    J._log_waiting({"out_of_quota": True, "checked": 0}, 10)
    J._log_waiting({"waiting_busy": 1, "checked": 0}, 10)
    assert len(lines) == 2 and "quota" in lines[0] and "busy" in lines[1]


def test_a_crop_miss_left_waiting_is_read_from_the_page_on_the_next_run(monkeypatch):
    """A crop miss whose whole-page reading was cut short (out of quota) is picked up again next time."""
    from backend.app.tests.test_quote_reading import FakeService, blank_pdf, page_of, row_for

    monkeypatch.setattr(settings, "QUOTE_FALLBACK_MODEL", "")
    ours = "সকল তফসিলি ব্যাংক প্রতি মাসে প্রতিবেদন দাখিল করবে।"
    above, below = "পূর্ববর্তী অনুচ্ছেদের শেষ লাইন এখানে আছে", "পরবর্তী অনুচ্ছেদের প্রথম লাইন এখানে আছে এবং আরও কিছু"
    page = page_of([ours])
    row = row_for(page, 0)
    vision._exhausted_until.clear()
    fake = FakeService([[[above, below]], 429])
    asyncio.run(R.check_page(page, [row], blank_pdf(), fake.sender()))
    assert row.status == "WAITING" and [x["kind"] for x in row.reads] == ["CROP_MISS"]

    vision._exhausted_until.clear()
    fake = FakeService([[[above, ours, below]]])
    out = asyncio.run(R.check_page(page, [row], blank_pdf(), fake.sender()))
    assert row.status == "CLEAN" and out["calls"] == 1
    assert [x["kind"] for x in row.reads] == ["CROP_MISS", "PAGE"]
