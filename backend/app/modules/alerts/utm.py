"""UTM tags on every link to our own site in every email we send, so analytics can tell who came back from an email.

One place only: the outbox sender (mailer.build_message) and the share email (share/mail.py) both call tag_email().
Each link to the site gets utm_source=email, utm_medium=email and utm_campaign=<email type>. Links to other sites,
images, API links (the one-click unsubscribe) and links that already carry a utm_source are left as they are.
"""
import html
import re
from typing import Optional, Tuple
from urllib.parse import parse_qsl, urlencode, urlsplit, urlunsplit

from backend.app.core.config import settings

# Outbox kind -> campaign name shown in analytics.
CAMPAIGNS = {
    "DIGEST": "daily_digest",
    "INSTANT": "alert",
    "RESET": "password_reset",
    "WELCOME": "welcome",
    "TEST": "test",
}

_HREF = re.compile(r'(href\s*=\s*")([^"]*)(")', re.IGNORECASE)
_TEXT_URL = re.compile(r"https?://[^\s<>\"']+")


def campaign_for(kind: Optional[str]) -> str:
    k = (kind or "").upper()
    return CAMPAIGNS.get(k, k.lower() or "email")


def _site_hosts() -> set:
    host = (urlsplit(settings.APP_PUBLIC_URL or "").hostname or "").lower()
    hosts = {"amarcircular.com", "www.amarcircular.com"}
    if host:
        hosts.add(host)
        hosts.add(host[4:] if host.startswith("www.") else "www." + host)
    return hosts


def tag_url(url: str, campaign: str) -> str:
    """The same URL with the three UTM tags added, or the URL unchanged when it is not a page on our site."""
    try:
        parts = urlsplit(url)
    except ValueError:
        return url
    if parts.scheme not in ("http", "https") or (parts.hostname or "").lower() not in _site_hosts():
        return url
    if parts.path.startswith(("/api/", "/ingest")) or parts.path.endswith((".png", ".jpg", ".svg", ".ico", ".pdf")):
        return url
    query = parse_qsl(parts.query, keep_blank_values=True)
    if any(k == "utm_source" for k, _ in query):
        return url
    query += [("utm_source", "email"), ("utm_medium", "email"), ("utm_campaign", campaign)]
    return urlunsplit((parts.scheme, parts.netloc, parts.path, urlencode(query), parts.fragment))


def tag_html(body: str, campaign: str) -> str:
    """Tags every <a href> in an HTML body. Image src attributes are not touched."""
    if not body:
        return body

    def sub(m: "re.Match") -> str:
        raw = html.unescape(m.group(2))
        tagged = tag_url(raw, campaign)
        return m.group(0) if tagged == raw else f"{m.group(1)}{html.escape(tagged, quote=True)}{m.group(3)}"

    return _HREF.sub(sub, body)


def tag_text(body: str, campaign: str) -> str:
    """Tags every bare URL in a plain-text body. Trailing punctuation stays outside the link."""
    if not body:
        return body

    def sub(m: "re.Match") -> str:
        url = m.group(0)
        tail = ""
        while url and url[-1] in ".,;:!?)":
            tail = url[-1] + tail
            url = url[:-1]
        return tag_url(url, campaign) + tail

    return _TEXT_URL.sub(sub, body)


def tag_email(text: str, html_body: str, campaign: str) -> Tuple[str, str]:
    return tag_text(text, campaign), tag_html(html_body, campaign)
