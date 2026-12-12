"""Every link to the site in every email carries utm_source=email, utm_medium=email, utm_campaign=<email type>."""
from datetime import date
from types import SimpleNamespace
from urllib.parse import parse_qs, urlsplit

import pytest

from backend.app.core.config import settings
from backend.app.modules.alerts import brand, mailer, utm
from backend.app.modules.share.mail import build_share_email

BASE = "https://amarcircular.com"


@pytest.fixture(autouse=True)
def _site(monkeypatch):
    monkeypatch.setattr(settings, "APP_PUBLIC_URL", BASE)
    monkeypatch.setattr(settings, "SMTP_FROM", "insights@amarcircular.com")


def tags(url):
    q = parse_qs(urlsplit(url).query)
    return {k: v[0] for k, v in q.items() if k.startswith("utm_")}


def test_tag_url_adds_three_tags_and_keeps_other_params():
    out = utm.tag_url(f"{BASE}/reset-password?token=a.b.c", "password_reset")
    assert parse_qs(urlsplit(out).query)["token"] == ["a.b.c"]
    assert tags(out) == {"utm_source": "email", "utm_medium": "email", "utm_campaign": "password_reset"}


@pytest.mark.parametrize("url", [
    "https://www.bb.org.bd/circular.pdf",          # other sites
    f"{BASE}/api/v1/email/unsubscribe/x.y",       # one-click unsubscribe endpoint
    f"{BASE}/icons/apple-touch-icon.png",         # images
    f"{BASE}/?utm_source=invite&utm_medium=x",    # already tagged
    "mailto:someone@example.com",
])
def test_tag_url_leaves_other_links_alone(url):
    assert utm.tag_url(url, "alert") == url


def test_digest_links_in_html_and_text_are_tagged():
    c = brand.DigestCircular(reference="BRPD 1", title="T", date="1 Dec 2026", url=f"{BASE}/circulars/abc")
    e = brand.daily_digest(BASE, "1 Dec 2026", [c], f"{BASE}/u/tok.sig")
    msg = mailer.build_message("a@b.c", e.subject, e.text, e.html, campaign=utm.campaign_for("DIGEST"))
    text = msg.get_body(("plain",)).get_content()
    html = msg.get_body(("html",)).get_content()
    for body in (text, html):
        assert "utm_campaign=daily_digest" in body
        assert "/circulars/abc?utm_source=email&amp;utm_medium=email" in body or \
               "/circulars/abc?utm_source=email&utm_medium=email" in body
    # the logo image is untouched, every site link in the HTML is tagged
    assert f'src="{BASE}/icons/apple-touch-icon.png"' in html
    import re
    hrefs = re.findall(r'href="([^"]+)"', html)
    assert hrefs and all("utm_source=email" in h for h in hrefs)
    # the List-Unsubscribe header is not changed
    assert "utm_" not in msg["List-Unsubscribe"]


def test_reset_link_keeps_its_token():
    e = brand.password_reset(BASE, f"{BASE}/reset-password?token=u1.99.sig")
    msg = mailer.build_message("a@b.c", e.subject, e.text, e.html, campaign=utm.campaign_for("RESET"))
    html = msg.get_body(("html",)).get_content()
    assert "reset-password?token=u1.99.sig&amp;utm_source=email&amp;utm_medium=email&amp;utm_campaign=password_reset" in html


@pytest.mark.parametrize("assign,campaign", [(False, "share"), (True, "assignment")])
def test_share_email_links_are_tagged(assign, campaign):
    doc = SimpleNamespace(id="d1", reference_number="BRPD 1", title="BRPD 1: Loans", publication_date=date(2026, 12, 1))
    msg = build_share_email(to=["x@y.z"], sender_name="Rahim", sender_email=None, doc=doc, view={}, note=None,
                            mind_map_png=None, pdf_bytes=None, is_assignment=assign)
    text = msg.get_body(("plain",)).get_content()
    assert f"{BASE}/?doc=d1&utm_source=email&utm_medium=email&utm_campaign={campaign}" in text


def test_campaign_names():
    assert [utm.campaign_for(k) for k in ("DIGEST", "INSTANT", "RESET", "WELCOME", "TEST")] == \
        ["daily_digest", "alert", "password_reset", "welcome", "test"]
