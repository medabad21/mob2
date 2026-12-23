from fastapi import FastAPI, HTTPException, Response
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel
from typing import Optional
import json
import os

app = FastAPI(title="MOB Dossier API")

# Enable CORS for mobile & web clients
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# Set JSON file path directly to mob-mobile-api-examples.json
JSON_FILE_PATH = os.path.join("app", "src", "main", "assets", "mob-mobile-api-examples.json")

def load_data():
    if not os.path.exists(JSON_FILE_PATH):
        raise HTTPException(status_code=404, detail="mob-mobile-api-examples.json file not found")

    with open(JSON_FILE_PATH, "r", encoding="utf-8") as f:
        root = json.load(f)

    # Extract items array from API structure
    if "list" in root and "response" in root["list"]:
        items = root["list"]["response"]["body"].get("items", [])
    elif "dossiers" in root:
        items = root["dossiers"]
    elif "mockDatabase" in root:
        items = root["mockDatabase"].get("dossiers", [])
    else:
        items = []

    return {"dossiers": items}

def save_data(items):
    if not os.path.exists(JSON_FILE_PATH):
        return
    with open(JSON_FILE_PATH, "r", encoding="utf-8") as f:
        root = json.load(f)

    if "list" in root and "response" in root["list"]:
        root["list"]["response"]["body"]["items"] = items
    elif "dossiers" in root:
        root["dossiers"] = items
    elif "mockDatabase" in root:
        root["mockDatabase"]["dossiers"] = items

    with open(JSON_FILE_PATH, "w", encoding="utf-8") as f:
        json.dump(root, f, ensure_ascii=False, indent=2)

class UpdateAddressRequest(BaseModel):
    address: Optional[str] = None
    result: Optional[str] = None
    workflowState: Optional[str] = "AtBrigadeTreated"

# Silences browser/probe favicon 404 warnings
@app.get("/favicon.ico", include_in_schema=False)
def favicon():
    return Response(status_code=204)

# 1. Health check endpoint
@app.get("/")
def root():
    return {"status": "online", "message": "MOB Dossiers FastAPI Server is running (using mob-mobile-api-examples.json)"}

# 2. Get ALL dossiers (for dashboard KPI counting & list display)
@app.get("/api/dossiers")
def get_dossiers():
    data = load_data()
    dossiers = data.get("dossiers", [])
    return {"total": len(dossiers), "dossiers": dossiers}

# 3. Get single dossier by ID
@app.get("/api/dossiers/{dossier_id}")
def get_dossier_by_id(dossier_id: str):
    data = load_data()
    dossiers = data.get("dossiers", [])
    clean_id = dossier_id.split("_")[0]
    for d in dossiers:
        d_id = d.get("dossierId") or d.get("id")
        if d_id == dossier_id or d_id == clean_id:
            return d
    raise HTTPException(status_code=404, detail="Dossier not found")

# 4. PUT endpoint to update dossier address & result in API
@app.put("/api/dossiers/{dossier_id}")
def update_dossier_address(dossier_id: str, req: UpdateAddressRequest):
    data = load_data()
    items = data.get("dossiers", [])
    clean_id = dossier_id.split("_")[0]
    found = False

    for d in items:
        d_id = d.get("dossierId") or d.get("id")
        if d_id == dossier_id or d_id == clean_id:
            if "initialInvestigatedAddress" not in d or not d["initialInvestigatedAddress"]:
                d["initialInvestigatedAddress"] = d.get("reservisteReferenceAddress") or d.get("address") or ""

            if req.result:
                d["latestLocalisationOutcome"] = req.result
                d["result"] = req.result

            if req.address and req.address.strip():
                d["reservisteReferenceAddress"] = req.address
                d["address"] = req.address

            if req.workflowState is not None:
                d["workflowState"] = req.workflowState
                d["treatment"] = "Traité par la brigade"
            found = True
            break

    if not found:
        raise HTTPException(status_code=404, detail="Dossier not found")

    save_data(items)
    return {"status": "success", "message": "Address updated successfully"}

if __name__ == "__main__":
    import uvicorn
    uvicorn.run("main:app", host="0.0.0.0", port=8081, reload=True)
