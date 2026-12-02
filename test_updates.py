import asyncio
import io
import unittest
from unittest.mock import patch

from fastapi import HTTPException

import app as defterdar_app


class TestAppUpdates(unittest.TestCase):
    def setUp(self):
        with defterdar_app._RELEASE_CACHE_LOCK:
            defterdar_app._RELEASE_CACHE["ts"] = 0.0
            defterdar_app._RELEASE_CACHE["data"] = None

    def test_parse_version_code(self):
        self.assertEqual(defterdar_app._parse_version_code("v101.07"), 10107)
        self.assertEqual(defterdar_app._parse_version_code("101.07"), 10107)
        self.assertEqual(defterdar_app._parse_version_code("v101.7"), 10107)
        self.assertEqual(defterdar_app._parse_version_code("v2.3.4"), 20304)
        self.assertEqual(defterdar_app._parse_version_code("v101.07-rc1"), 10107)
        self.assertEqual(defterdar_app._parse_version_code("invalid"), 0)

    def test_latest_release_picks_highest_apk_version(self):
        mock_releases = [
            {
                "tag_name": "v101.08",
                "draft": True,
                "body": "Draft release",
                "published_at": "2026-12-01T10:00:00Z",
                "assets": [{"name": "defterdar-v101.08.apk", "size": 1000}],
            },
            {
                "tag_name": "v101.06",
                "draft": False,
                "body": "Old release",
                "published_at": "2026-11-28T10:00:00Z",
                "assets": [{"name": "defterdar-v101.06.apk", "size": 2000}],
            },
            {
                "tag_name": "v101.07",
                "draft": False,
                "body": "- Yeni logo\n- Guncelleme bildirimi",
                "published_at": "2026-12-01T12:00:00Z",
                "assets": [{"name": "defterdar-v101.07.apk", "size": 4500000}],
            },
        ]
        with patch.object(defterdar_app, "_fetch_github_json", return_value=mock_releases):
            body = defterdar_app.get_latest_app_release(force=True)
        self.assertEqual(body["tag"], "v101.07")
        self.assertEqual(body["version_name"], "101.07")
        self.assertEqual(body["version_code"], 10107)
        self.assertTrue(body["has_apk"])
        self.assertEqual(body["apk_name"], "defterdar-v101.07.apk")
        self.assertEqual(body["apk_size"], 4500000)
        self.assertEqual(body["download_path"], "/api/app/download-apk/v101.07")

    def test_download_apk_rejects_invalid_tag(self):
        for bad in ("../secret", "bad tag!", "", "a" * 50):
            with self.assertRaises(HTTPException) as ctx:
                defterdar_app.download_release_apk(bad)
            self.assertEqual(ctx.exception.status_code, 400)

    def test_download_apk_streams_bytes(self):
        mock_rel = {
            "tag_name": "v101.07",
            "assets": [
                {
                    "name": "defterdar-v101.07.apk",
                    "size": 12,
                    "url": "https://api.github.com/repos/lyldz/defterdar/releases/assets/123",
                }
            ],
        }
        fake_stream = io.BytesIO(b"PK\x03\x04FAKEAPK!")
        with patch.object(defterdar_app, "_fetch_github_json", return_value=mock_rel), patch.object(
            defterdar_app.urllib.request, "urlopen", return_value=fake_stream
        ):
            resp = defterdar_app.download_release_apk("v101.07")

        async def _collect():
            chunks = []
            async for c in resp.body_iterator:
                chunks.append(c)
            return b"".join(chunks)

        data = asyncio.run(_collect())
        self.assertEqual(data, b"PK\x03\x04FAKEAPK!")
        self.assertEqual(resp.media_type, "application/vnd.android.package-archive")
        self.assertEqual(resp.headers.get("content-length"), "12")


if __name__ == "__main__":
    unittest.main()
