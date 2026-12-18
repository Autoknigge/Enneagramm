"""Lädt ein AAB in eine Play-Spur und setzt dabei die Länder (Länder-Auswahl des Tests).
Umgebung: PLAY_JSON (Dienstkonto), PACKAGE, TRACK, AAB, COUNTRIES (z. B. DE,AT,CH), NOTES (optional)."""
import json, os
from google.oauth2 import service_account
from googleapiclient.discovery import build
from googleapiclient.http import MediaFileUpload

cred = service_account.Credentials.from_service_account_info(
    json.loads(os.environ["PLAY_JSON"]), scopes=["https://www.googleapis.com/auth/androidpublisher"])
svc = build("androidpublisher", "v3", credentials=cred, cache_discovery=False)
pkg, track = os.environ["PACKAGE"], os.environ["TRACK"]
countries = [c.strip().upper() for c in os.environ["COUNTRIES"].split(",") if c.strip()]
edit = svc.edits().insert(packageName=pkg, body={}).execute()["id"]
bundle = svc.edits().bundles().upload(packageName=pkg, editId=edit, media_body=MediaFileUpload(
    os.environ["AAB"], mimetype="application/octet-stream", resumable=True)).execute()
code = bundle["versionCode"]
print("Version hochgeladen: Code", code)
release = {"status": os.environ.get("STATUS", "completed"), "versionCodes": [str(code)],
           "countryTargeting": {"countries": countries, "includeRestOfWorld": False}}
if release["status"] == "inProgress": release["userFraction"] = float(os.environ.get("FRACTION", "0.99"))
notes = os.environ.get("NOTES", "").strip()
if notes:
    release["releaseNotes"] = [{"language": "de-DE", "text": notes[:500]}]
svc.edits().tracks().update(packageName=pkg, editId=edit, track=track,
    body={"track": track, "releases": [release]}).execute()
svc.edits().commit(packageName=pkg, editId=edit).execute()
print("Spur", track, "aktualisiert, Länder:", ",".join(countries))
