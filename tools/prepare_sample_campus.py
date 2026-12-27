"""Prepare reproducible local SCAR campus fixture data (no personal data).

Run from the project root with Python 3:
    python tools/prepare_sample_campus.py
Writes data/sample-campus.json (gitignored) with rooms, laboratories, equipment,
lab instructor assignment indices, reservation templates, and fault report templates.
"""
from datetime import date, datetime, timedelta
import json
from pathlib import Path
import random


def build_lecture_hall_rooms():
    block = "Lecture Hall Building"
    specs = [
        # Floor 1
        ("LH-101 Main Auditorium", 220, "Tiered seating, dual laser projectors, PA wireless mics, lecture capture, AC", "AVAILABLE"),
        ("LH-102 Lecture Hall", 140, "Tiered seating, laser projector, dual whiteboards, wireless mic kit, AC", "OCCUPIED"),
        ("LH-103 Lecture Hall", 140, "Tiered seating, laser projector, acoustic paneling, lecture capture, AC", "AVAILABLE"),
        ("LH-104 Seminar Room", 45, "Movable desks, interactive display, whiteboard, HDMI hub", "AVAILABLE"),
        ("LH-105 Seminar Room", 45, "Movable desks, short-throw projector, whiteboard, power strips", "AVAILABLE"),
        ("LH-106 Lecture Room", 80, "Fixed desks, ceiling projector, document camera, acoustic paneling", "AVAILABLE"),
        # Floor 2
        ("LH-201 Lecture Hall", 120, "Tiered seating, dual screens, lecture capture, wireless mic kit, AC", "AVAILABLE"),
        ("LH-202 Lecture Hall", 120, "Tiered seating, laser projector, dual whiteboards, AC", "AVAILABLE"),
        ("LH-203 Lecture Room", 75, "Ceiling projector, wide whiteboard, podium microphone, AC", "AVAILABLE"),
        ("LH-204 Lecture Room", 75, "Ceiling projector, document camera, whiteboard, AC", "AVAILABLE"),
        ("LH-205 Discussion Room", 30, "Roundtable seating, 75-inch smart display, glass board, video conferencing", "AVAILABLE"),
        ("LH-206 Smart Classroom", 60, "Dual smart boards, hybrid video conferencing, ceiling mics, AC", "AVAILABLE"),
        # Floor 3
        ("LH-301 Lecture Room", 85, "Ceiling projector, podium audio, dual whiteboards, blackout blinds", "AVAILABLE"),
        ("LH-302 Lecture Room", 85, "Ceiling projector, document camera, dual whiteboards, AC", "AVAILABLE"),
        ("LH-303 Lecture Room", 65, "Short-throw projector, movable seating, whiteboard wall", "AVAILABLE"),
        ("LH-304 Smart Classroom", 55, "Interactive display, lecture capture, USB-C lectern, AC", "UNDER_MAINTENANCE"),
        ("LH-305 Tutorial Room", 35, "Group tables, ceiling projector, whiteboard, power outlets", "AVAILABLE"),
        ("LH-306 Tutorial Room", 35, "Group tables, smart display, whiteboard, Ethernet drops", "AVAILABLE"),
        # Floor 4
        ("LH-401 Lecture Room", 80, "Laser projector, wide whiteboard, acoustic panels, AC", "AVAILABLE"),
        ("LH-402 Lecture Room", 80, "Laser projector, document camera, podium audio, AC", "AVAILABLE"),
        ("LH-403 Graduate Seminar", 32, "Conference table, 4K display, video conferencing bar, glass board", "AVAILABLE"),
        ("LH-404 Graduate Seminar", 32, "Conference table, 4K display, whiteboard, acoustic glass wall", "AVAILABLE"),
        ("LH-405 Capstone Studio", 40, "Writable walls, mobile displays, studio lighting, team power pods", "AVAILABLE"),
        ("LH-406 Conference Hall", 100, "Dual laser projectors, stage microphones, live streaming kit, AC", "AVAILABLE"),
    ]
    rooms = []
    for name, capacity, features, status in specs:
        rooms.append({
            "kind": "LECTURE_ROOM",
            "name": name,
            "block": block,
            "capacity": capacity,
            "features": features,
            "status": status,
        })
    return rooms


def build_lab_buildings():
    buildings = [
        ("Lab Building A - Computing", [
            ("LA-101 Programming Lab 1", 40, "40 Linux/Windows workstations, ceiling projector, gigabit LAN, AC", "AVAILABLE", "cs"),
            ("LA-102 Intro Computing Lab", 36, "36 desktop workstations, smart display, whiteboard, power floor boxes", "AVAILABLE", "cs"),
            ("LA-201 Software Engineering Lab", 35, "Dual-monitor stations, agile boards, projector, conferencing camera", "AVAILABLE", "cs"),
            ("LA-202 Database Systems Lab", 32, "High-RAM workstations, local server rack, projector, AC", "OCCUPIED", "cs"),
            ("LA-301 Networking & Cisco Lab", 28, "Managed switch racks, patch panels, VLAN benches, wall projector", "AVAILABLE", "net"),
            ("LA-302 Cybersecurity Sandbox Lab", 24, "Isolated VLAN workstations, rack firewall appliance, dual displays", "AVAILABLE", "net"),
            ("LA-401 AI & Machine Learning Lab", 24, "GPU compute nodes, dual-monitor desks, smart board, dedicated cooling", "AVAILABLE", "ai"),
            ("LA-402 Cloud & Systems Lab", 26, "Cluster server rack, UPS backup, thin-client benches, AC", "AVAILABLE", "ai"),
        ]),
        ("Lab Building B - Biology", [
            ("LB-101 General Biology Lab 1", 30, "Wet benches, sinks, eyewash station, specimen fridge, projector", "AVAILABLE", "bio"),
            ("LB-102 Anatomy & Histology Lab", 26, "Slide prep stations, brightfield microscopes, anatomical models, sink", "AVAILABLE", "bio"),
            ("LB-201 Microbiology Lab", 24, "Biosafety cabinets, autoclave access, incubators, chemical-resistant tops", "AVAILABLE", "bio_adv"),
            ("LB-202 Cell Culture Lab", 18, "Positive-pressure airlock, CO2 incubators, laminar flow hoods, cold storage", "OCCUPIED", "bio_adv"),
            ("LB-301 Genetics & PCR Lab", 20, "Thermal cycler bench, gel electrophoresis bay, UV transilluminator, -20C freezer", "AVAILABLE", "bio_adv"),
            ("LB-302 Biochemistry Lab", 24, "Fume hood, reagent shelving, centrifuge bay, pH calibration bench", "AVAILABLE", "bio"),
            ("LB-401 Botany & Ecology Lab", 22, "Growth chambers, stereo microscopes, herbarium cabinets, sink", "AVAILABLE", "bio"),
            ("LB-402 Bioinformatics Lab", 24, "High-memory workstations, dual monitors, sequence analysis display, AC", "AVAILABLE", "cs"),
        ]),
        ("Lab Building C - Chemistry", [
            ("LC-101 General Chemistry Lab 1", 30, "Fume hoods, acid-resistant benches, emergency shower, eyewash, gas lines", "AVAILABLE", "chem"),
            ("LC-102 General Chemistry Lab 2", 30, "Fume hoods, titration stations, deionized water taps, safety cabinet", "AVAILABLE", "chem"),
            ("LC-201 Organic Chemistry Lab", 24, "Ducted fume hoods, rotary evaporator bay, flammable storage, emergency shower", "AVAILABLE", "chem_adv"),
            ("LC-202 Inorganic Chemistry Lab", 24, "Fume hoods, drying ovens, glovebox bay, analytical balance table", "AVAILABLE", "chem"),
            ("LC-301 Analytical Chemistry Lab", 22, "Anti-vibration balance tables, titration racks, fume hood, DI water", "UNDER_MAINTENANCE", "chem_adv"),
            ("LC-302 Physical Chemistry Lab", 20, "Calorimetry benches, laser optics rail, temperature baths, fume hood", "AVAILABLE", "chem"),
            ("LC-401 Spectroscopy & HPLC Lab", 16, "Climate-controlled instrument room, nitrogen manifold, UPS, vented exhaust", "AVAILABLE", "chem_inst"),
            ("LC-402 Environmental Chemistry Lab", 22, "Sample prep hoods, conductivity benches, cold storage, filtration sink", "AVAILABLE", "chem"),
        ]),
        ("Lab Building D - Electronics", [
            ("LD-101 Basic Circuits Lab", 28, "ESD benches, dual power rails, breadboard kits, wall projector", "AVAILABLE", "elec"),
            ("LD-102 Analog Electronics Lab", 26, "ESD benches, oscilloscope racks, function generators, isolation transformers", "AVAILABLE", "elec"),
            ("LD-201 Digital Logic & FPGA Lab", 26, "FPGA dev stations, logic analyzers, PC benches, smart board", "AVAILABLE", "elec"),
            ("LD-202 Microcontrollers & IoT Lab", 24, "Embedded benches, RF shielding corner, Wi-Fi testbed, storage lockers", "AVAILABLE", "elec_adv"),
            ("LD-301 PCB Fabrication & Soldering Lab", 20, "Fume extractors, ESD soldering bays, hot-air rework bench, microscope", "AVAILABLE", "pcb"),
            ("LD-302 Signals & RF Lab", 20, "Spectrum analyzers, RF attenuator benches, shielded enclosure, AC", "AVAILABLE", "rf"),
            ("LD-401 Power Electronics Lab", 20, "High-voltage interlocks, isolation benches, motor test rig, emergency stop", "AVAILABLE", "elec_adv"),
            ("LD-402 Robotics & Control Lab", 18, "Safety floor grid, robotic arm mounts, motion capture truss, workshop sink", "AVAILABLE", "robotics"),
        ]),
        ("Lab Building E - Fabrication", [
            ("LE-101 FDM 3D Printer Room", 18, "HEPA air filtration, filament dry boxes, print beds, fire suppression", "AVAILABLE", "fdm"),
            ("LE-102 Resin 3D Printing Lab", 14, "Negative-pressure exhaust, UV curing zone, IPA wash station, nitrile station", "AVAILABLE", "resin"),
            ("LE-201 Laser Cutting & Vinyl Lab", 16, "Ducted fume extraction, laser interlocks, material racks, fire extinguisher", "AVAILABLE", "laser"),
            ("LE-202 CAD/CAM Design Studio", 30, "CAD workstations, color plotter, critique wall, 4K display", "AVAILABLE", "cs"),
            ("LE-301 CNC Prototyping Workshop", 14, "Acoustic enclosures, dust collection, tool cribs, safety glasses station", "AVAILABLE", "cnc"),
            ("LE-302 Materials Testing Lab", 18, "Concrete floor slab, universal tester bay, hardness gauges, PPE lockers", "AVAILABLE", "materials"),
            ("LE-401 Rapid Prototyping Studio", 22, "Assembly tables, soldering corner, FDM printers, hand-tool pegboards", "AVAILABLE", "fdm"),
            ("LE-402 Interdisciplinary Maker Lab", 24, "Modular workbenches, electronics + 3D print pods, whiteboards, storage bins", "AVAILABLE", "maker"),
        ]),
    ]
    rooms = []
    for block, specs in buildings:
        for name, capacity, features, status, profile in specs:
            rooms.append({
                "kind": "LABORATORY",
                "name": name,
                "block": block,
                "capacity": capacity,
                "features": features,
                "status": status,
                "profile": profile,
            })
    return rooms


def equip_item(room_name, kind, name, model, eq_type, status="AVAILABLE", days_ago=180):
    return {
        "room_name": room_name,
        "kind": kind,
        "name": name,
        "model": model,
        "type": eq_type,
        "status": status,
        "import_days_ago": days_ago,
    }


def build_equipment(rooms, rng):
    items = []
    for room in rooms:
        rname = room["name"]
        if room["kind"] == "LECTURE_ROOM":
            code = rname.split()[0]
            if room["capacity"] >= 100:
                items.append(equip_item(rname, "EQUIPMENT", f"{code} Laser Projector", "Epson EB-L630U", "PROJECTOR",
                                        "UNDER_MAINTENANCE" if rname.startswith("LH-304") else "AVAILABLE", rng.randint(90, 540)))
                items.append(equip_item(rname, "EQUIPMENT", f"{code} Wireless Mic Kit", "Shure SLXD24/SM58", "AUDIO", "AVAILABLE", rng.randint(60, 420)))
                items.append(equip_item(rname, "EQUIPMENT", f"{code} Lecture Capture Camera", "PTZOptics 20X-SDI", "CAMERA", "AVAILABLE", rng.randint(120, 500)))
            elif "Smart" in rname or "Discussion" in rname or "Graduate" in rname:
                items.append(equip_item(rname, "EQUIPMENT", f"{code} Interactive Display", "SMART Board MX075", "DISPLAY",
                                        "UNDER_MAINTENANCE" if rname.startswith("LH-304") else "AVAILABLE", rng.randint(45, 360)))
                items.append(equip_item(rname, "EQUIPMENT", f"{code} Video Conference Bar", "Logitech Rally Bar", "AV_SYSTEM", "AVAILABLE", rng.randint(45, 300)))
            else:
                items.append(equip_item(rname, "EQUIPMENT", f"{code} Ceiling Projector", "BenQ LH730", "PROJECTOR", "AVAILABLE", rng.randint(120, 620)))
                items.append(equip_item(rname, "EQUIPMENT", f"{code} Document Camera", "Elmo PX-30E", "CAMERA", "AVAILABLE", rng.randint(90, 520)))
            continue

        code = rname.split()[0]
        p = room["profile"]
        if p == "cs":
            for n in range(1, 5):
                items.append(equip_item(rname, "COMPUTER", f"{code} Workstation {n:02d}", "Dell OptiPlex 7010", "COMPUTER", "AVAILABLE", rng.randint(60, 450)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Ceiling Projector", "Epson PowerLite L520U", "PROJECTOR", "AVAILABLE", rng.randint(120, 480)))
        elif p == "net":
            for n in range(1, 4):
                items.append(equip_item(rname, "COMPUTER", f"{code} Lab PC {n:02d}", "HP Z2 Mini G9", "COMPUTER", "AVAILABLE", rng.randint(60, 400)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Managed Switch Rack", "Cisco Catalyst 9200", "NETWORK", "AVAILABLE", rng.randint(150, 600)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Firewall Appliance", "Fortinet FortiGate 60F", "NETWORK", "AVAILABLE", rng.randint(120, 480)))
        elif p == "ai":
            for n in range(1, 3):
                items.append(equip_item(rname, "COMPUTER", f"{code} GPU Node {n:02d}", "NVIDIA RTX 4090 Tower", "COMPUTER", "AVAILABLE", rng.randint(30, 240)))
            items.append(equip_item(rname, "COMPUTER", f"{code} Admin Console", "Lenovo ThinkStation P3", "COMPUTER", "AVAILABLE", rng.randint(60, 320)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Rack UPS", "APC Smart-UPS 3000VA", "POWER", "AVAILABLE", rng.randint(180, 550)))
        elif p == "bio":
            for n in range(1, 4):
                items.append(equip_item(rname, "EQUIPMENT", f"{code} Microscope {n:02d}", "Olympus CX23", "MICROSCOPE", "AVAILABLE", rng.randint(90, 600)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Micropipette Set", "Gilson Pipetman L", "LAB_KIT", "AVAILABLE", rng.randint(60, 300)))
        elif p == "bio_adv":
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Biosafety Cabinet", "Esco Class II A2", "SAFETY_CABINET", "AVAILABLE", rng.randint(120, 520)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Microcentrifuge", "Eppendorf 5425R", "CENTRIFUGE", "AVAILABLE", rng.randint(80, 420)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Thermal Cycler", "Bio-Rad T100 PCR", "ANALYZER", "AVAILABLE", rng.randint(100, 480)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Incubator", "Thermo Heratherm IGS60", "INCUBATOR", "AVAILABLE", rng.randint(140, 560)))
        elif p == "chem":
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Analytical Balance", "Mettler Toledo ME204", "BALANCE", "AVAILABLE", rng.randint(90, 500)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} pH/EC Meter", "Hanna HI5522", "METER", "AVAILABLE", rng.randint(60, 380)))
            for n in range(1, 3):
                items.append(equip_item(rname, "EQUIPMENT", f"{code} Hotplate Stirrer {n:02d}", "IKA RCT basic", "STIRRER", "AVAILABLE", rng.randint(90, 480)))
        elif p == "chem_adv":
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Rotary Evaporator", "Buchi R-300", "EVAPORATOR", "AVAILABLE", rng.randint(120, 520)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Analytical Balance", "Sartorius Quintix224", "BALANCE",
                                    "UNDER_MAINTENANCE" if rname.startswith("LC-301") else "AVAILABLE", rng.randint(100, 490)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Titration Unit", "Metrohm 848 Titrino", "ANALYZER", "AVAILABLE", rng.randint(90, 440)))
        elif p == "chem_inst":
            items.append(equip_item(rname, "EQUIPMENT", f"{code} HPLC System", "Agilent 1260 Infinity II", "SPECTROMETER", "AVAILABLE", rng.randint(150, 620)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} UV-Vis Spectrophotometer", "Shimadzu UV-1900i", "SPECTROMETER", "AVAILABLE", rng.randint(110, 500)))
            items.append(equip_item(rname, "COMPUTER", f"{code} Instrument Controller", "Dell Precision 3660", "COMPUTER", "AVAILABLE", rng.randint(90, 420)))
        elif p == "elec":
            for n in range(1, 3):
                items.append(equip_item(rname, "EQUIPMENT", f"{code} Oscilloscope {n:02d}", "Tektronix TBS2104B", "OSCILLOSCOPE", "AVAILABLE", rng.randint(90, 480)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Bench Power Supply", "Rigol DP832", "POWER_SUPPLY", "AVAILABLE", rng.randint(60, 400)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Function Generator", "Siglent SDG2042X", "GENERATOR", "AVAILABLE", rng.randint(80, 420)))
        elif p == "elec_adv":
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Logic Analyzer", "Saleae Logic Pro 16", "ANALYZER", "AVAILABLE", rng.randint(50, 320)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Digital Oscilloscope", "Keysight DSOX1204G", "OSCILLOSCOPE", "AVAILABLE", rng.randint(90, 440)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Programmable Supply", "BK Precision 9130B", "POWER_SUPPLY", "AVAILABLE", rng.randint(100, 460)))
        elif p == "pcb":
            for n in range(1, 3):
                items.append(equip_item(rname, "EQUIPMENT", f"{code} Soldering Station {n:02d}", "Hakko FX-888D", "SOLDERING", "AVAILABLE", rng.randint(70, 380)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Hot Air Rework", "Quick 861DW", "REWORK", "AVAILABLE", rng.randint(100, 420)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Inspection Microscope", "AmScope SM-4TZ", "MICROSCOPE", "AVAILABLE", rng.randint(120, 480)))
        elif p == "rf":
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Spectrum Analyzer", "Rigol DSA815-TG", "ANALYZER", "AVAILABLE", rng.randint(140, 560)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Vector Network Analyzer", "NanoVNA-H4 Pro", "ANALYZER", "AVAILABLE", rng.randint(60, 280)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} RF Signal Generator", "Siglent SSG3021X", "GENERATOR", "AVAILABLE", rng.randint(120, 490)))
        elif p == "robotics":
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Robotic Arm", "Universal Robots UR3e", "ROBOTICS", "AVAILABLE", rng.randint(120, 500)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} LiDAR Dev Kit", "RPLiDAR S2", "SENSOR", "AVAILABLE", rng.randint(45, 240)))
            items.append(equip_item(rname, "COMPUTER", f"{code} Control Workstation", "HP Z2 Tower G9", "COMPUTER", "AVAILABLE", rng.randint(90, 360)))
        elif p == "fdm":
            items.append(equip_item(rname, "EQUIPMENT", f"{code} 3D Printer 01", "Prusa MK4", "3D_PRINTER", "AVAILABLE", rng.randint(40, 320)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} 3D Printer 02", "Bambu Lab X1-Carbon", "3D_PRINTER", "AVAILABLE", rng.randint(30, 260)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Filament Dryer", "Sunlu S4", "ACCESSORY", "AVAILABLE", rng.randint(30, 200)))
        elif p == "resin":
            items.append(equip_item(rname, "EQUIPMENT", f"{code} SLA Printer 01", "Formlabs Form 4", "3D_PRINTER", "AVAILABLE", rng.randint(60, 280)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Wash & Cure Station", "Form Wash L", "ACCESSORY", "AVAILABLE", rng.randint(60, 280)))
        elif p == "laser":
            items.append(equip_item(rname, "EQUIPMENT", f"{code} CO2 Laser Cutter", "Epilog Fusion Edge 24", "LASER_CUTTER", "AVAILABLE", rng.randint(120, 520)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Vinyl Cutter", "Silhouette Cameo 5", "CUTTER", "AVAILABLE", rng.randint(45, 240)))
        elif p == "cnc":
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Desktop CNC Mill", "Carbide Nomad 3", "CNC", "AVAILABLE", rng.randint(120, 480)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Dust Extractor", "Festool CT 26 E", "SAFETY", "AVAILABLE", rng.randint(120, 480)))
        elif p == "materials":
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Universal Tester", "Instron 3400", "TESTER", "AVAILABLE", rng.randint(180, 620)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Hardness Tester", "Mitutoyo HR-320MS", "TESTER", "AVAILABLE", rng.randint(140, 520)))
        elif p == "maker":
            items.append(equip_item(rname, "EQUIPMENT", f"{code} 3D Printer", "Prusa XL", "3D_PRINTER", "AVAILABLE", rng.randint(40, 240)))
            items.append(equip_item(rname, "COMPUTER", f"{code} Design Kiosk", "Dell OptiPlex 7010", "COMPUTER", "AVAILABLE", rng.randint(80, 320)))
            items.append(equip_item(rname, "EQUIPMENT", f"{code} Soldering Station", "Hakko FX-888D", "SOLDERING", "AVAILABLE", rng.randint(90, 360)))

    # Mark a realistic subset of equipment items under maintenance or occupied (matching fault reports later)
    status_overrides = {
        "LA-101 Workstation 04": "UNDER_MAINTENANCE",
        "LA-301 Managed Switch Rack": "OCCUPIED",
        "LB-101 Microscope 02": "UNDER_MAINTENANCE",
        "LB-201 Microcentrifuge": "UNDER_MAINTENANCE",
        "LC-401 HPLC System": "UNDER_MAINTENANCE",
        "LD-102 Oscilloscope 01": "UNDER_MAINTENANCE",
        "LD-301 Soldering Station 02": "UNDER_MAINTENANCE",
        "LE-101 3D Printer 01": "UNDER_MAINTENANCE",
        "LE-201 CO2 Laser Cutter": "UNDER_MAINTENANCE",
        "LE-301 Desktop CNC Mill": "UNDER_MAINTENANCE",
        "LA-202 Workstation 01": "OCCUPIED",
        "LB-202 Biosafety Cabinet": "OCCUPIED",
        "LE-101 3D Printer 02": "OCCUPIED",
        "LD-402 Robotic Arm": "OCCUPIED",
        "LH-102 Laser Projector": "OCCUPIED",
        "LH-102 Wireless Mic Kit": "OCCUPIED",
    }
    for item in items:
        if item["name"] in status_overrides:
            item["status"] = status_overrides[item["name"]]
    return items


def build_lab_assignments():
    # Assign 16 of the 20 instructors to 16 labs (leaving 4 unassigned instructors for assignment demos).
    # Instructor indices 0 and 1 (our 2 featured demo instructors) get assigned labs right away!
    lab_names = [
        "LA-201 Software Engineering Lab",
        "LB-101 General Biology Lab 1",
        "LA-101 Programming Lab 1",
        "LA-301 Networking & Cisco Lab",
        "LA-401 AI & Machine Learning Lab",
        "LB-201 Microbiology Lab",
        "LB-301 Genetics & PCR Lab",
        "LB-402 Bioinformatics Lab",
        "LC-101 General Chemistry Lab 1",
        "LC-201 Organic Chemistry Lab",
        "LC-401 Spectroscopy & HPLC Lab",
        "LD-101 Basic Circuits Lab",
        "LD-202 Microcontrollers & IoT Lab",
        "LD-402 Robotics & Control Lab",
        "LE-101 FDM 3D Printer Room",
        "LE-202 CAD/CAM Design Studio",
    ]
    return [{"instructor_index": idx, "lab_name": name} for idx, name in enumerate(lab_names)]


def build_reservations(rooms, equipment, today_dt, rng):
    available_rooms = [r["name"] for r in rooms if r["status"] != "UNDER_MAINTENANCE"]
    available_equipment = [e["name"] for e in equipment if e["status"] != "UNDER_MAINTENANCE"]
    booked_slots = set()  # (target_type, target_name, date_str, start_hour)
    reservations = []

    def try_add(role, user_idx, target_type, target_name, day_offset, start_hour, duration,
                status, rescheduled=False, cancelled_by_admin=False):
        day = today_dt + timedelta(days=day_offset)
        # Ensure no overlap on same target and day
        for h in range(start_hour, start_hour + duration):
            if (target_type, target_name, day.isoformat(), h) in booked_slots:
                return False
        for h in range(start_hour, start_hour + duration):
            booked_slots.add((target_type, target_name, day.isoformat(), h))
        start_dt = datetime(day.year, day.month, day.day, start_hour, 0)
        end_dt = start_dt + timedelta(hours=duration)
        created_at = start_dt - timedelta(days=rng.randint(1, 5), hours=rng.randint(1, 4))
        prev_start = None
        prev_end = None
        if rescheduled:
            prev_start = (start_dt - timedelta(hours=2)).isoformat(timespec="seconds")
            prev_end = (end_dt - timedelta(hours=2)).isoformat(timespec="seconds")
        reservations.append({
            "role": role,
            "user_index": user_idx,
            "target_type": target_type,
            "target_name": target_name,
            "start_time": start_dt.isoformat(timespec="seconds"),
            "end_time": end_dt.isoformat(timespec="seconds"),
            "created_at": created_at.isoformat(timespec="seconds"),
            "status": status,
            "rescheduled": rescheduled,
            "previous_start_time": prev_start,
            "previous_end_time": prev_end,
            "cancelled_by_admin": cancelled_by_admin,
        })
        return True

    # Guaranteed rich fixtures for featured sample users (student 0, 1; instructor 0, 1)
    curated = [
        # Student 0
        ("STUDENT", 0, "ROOM", "LH-104 Seminar Room", -9, 10, 2, "CHECKED_OUT", False, False),
        ("STUDENT", 0, "EQUIPMENT", "LE-101 3D Printer 02", -3, 14, 2, "CHECKED_OUT", True, False),
        ("STUDENT", 0, "ROOM", "LA-101 Programming Lab 1", -1, 9, 2, "CANCELLED", False, False),
        ("STUDENT", 0, "ROOM", "LH-205 Discussion Room", 2, 11, 2, "RESERVED", False, False),
        ("STUDENT", 0, "EQUIPMENT", "LD-102 Oscilloscope 02", 4, 15, 2, "RESERVED", True, False),
        # Student 1
        ("STUDENT", 1, "ROOM", "LB-101 General Biology Lab 1", -7, 13, 2, "CHECKED_OUT", False, False),
        ("STUDENT", 1, "EQUIPMENT", "LB-101 Microscope 01", -2, 10, 2, "CHECKED_OUT", False, False),
        ("STUDENT", 1, "ROOM", "LE-202 CAD/CAM Design Studio", 1, 14, 2, "RESERVED", False, False),
        ("STUDENT", 1, "ROOM", "LH-305 Tutorial Room", 5, 9, 2, "RESERVED", False, False),
        # Instructor 0 (assigned LA-201 Software Engineering Lab)
        ("INSTRUCTOR", 0, "ROOM", "LH-101 Main Auditorium", -10, 9, 2, "CHECKED_OUT", False, False),
        ("INSTRUCTOR", 0, "ROOM", "LA-201 Software Engineering Lab", -4, 10, 3, "CHECKED_OUT", True, False),
        ("INSTRUCTOR", 0, "ROOM", "LH-206 Smart Classroom", 0, 10, 2, "CHECKED_IN", False, False),
        ("INSTRUCTOR", 0, "ROOM", "LA-201 Software Engineering Lab", 2, 14, 2, "RESERVED", False, False),
        ("INSTRUCTOR", 0, "ROOM", "LH-406 Conference Hall", 6, 9, 2, "RESERVED", False, False),
        # Instructor 1 (assigned LB-101 General Biology Lab 1)
        ("INSTRUCTOR", 1, "ROOM", "LB-101 General Biology Lab 1", -8, 9, 3, "CHECKED_OUT", False, False),
        ("INSTRUCTOR", 1, "EQUIPMENT", "LB-201 Biosafety Cabinet", -5, 13, 2, "CHECKED_OUT", False, False),
        ("INSTRUCTOR", 1, "ROOM", "LH-201 Lecture Hall", -2, 11, 2, "CANCELLED", False, True),
        ("INSTRUCTOR", 1, "ROOM", "LB-101 General Biology Lab 1", 3, 9, 3, "RESERVED", False, False),
        ("INSTRUCTOR", 1, "EQUIPMENT", "LB-301 Thermal Cycler", 5, 13, 2, "RESERVED", False, False),
    ]
    for entry in curated:
        assert try_add(*entry), f"Curated reservation overlapped: {entry}"

    # Fill to ~110 total realistic reservations across past 21 days -> next 14 days
    attempts = 0
    while len(reservations) < 110 and attempts < 2000:
        attempts += 1
        role = "INSTRUCTOR" if rng.random() < 0.34 else "STUDENT"
        user_idx = rng.randrange(20 if role == "INSTRUCTOR" else 80)
        target_type = "ROOM" if rng.random() < 0.68 else "EQUIPMENT"
        target_name = rng.choice(available_rooms if target_type == "ROOM" else available_equipment)
        day_offset = rng.randint(-21, 14)
        start_hour = rng.choice([8, 9, 10, 11, 13, 14, 15, 16, 17])
        duration = rng.choice([1, 2, 2, 3])
        rescheduled = rng.random() < 0.16
        cancelled_by_admin = False

        if day_offset < -1:
            status = "CANCELLED" if rng.random() < 0.18 else "CHECKED_OUT"
            cancelled_by_admin = status == "CANCELLED" and rng.random() < 0.25
        elif day_offset in (-1, 0):
            status = rng.choices(["CHECKED_OUT", "CHECKED_IN", "RESERVED"], weights=[4, 3, 3])[0]
        else:
            status = "CANCELLED" if rng.random() < 0.12 else "RESERVED"
            cancelled_by_admin = status == "CANCELLED" and rng.random() < 0.2

        try_add(role, user_idx, target_type, target_name, day_offset, start_hour, duration,
                status, rescheduled=rescheduled and status != "CANCELLED",
                cancelled_by_admin=cancelled_by_admin)

    reservations.sort(key=lambda r: r["start_time"])
    return reservations


def build_fault_reports(today_dt):
    entries = [
        # Severe / maintenance-linked active faults (matching UNDER_MAINTENANCE rooms/equipment)
        ("INSTRUCTOR", 0, "ROOM", "LH-304 Smart Classroom",
         "Overhead lectern HDMI matrix drops signal intermittently after 10 minutes of use.", "IN_PROGRESS", -5, None),
        ("INSTRUCTOR", 1, "ROOM", "LC-301 Analytical Chemistry Lab",
         "Main fume hood airflow alarm triggers intermittently when sash is raised above 30 cm.", "IN_PROGRESS", -4, None),
        ("STUDENT", 0, "EQUIPMENT", "LE-101 3D Printer 01",
         "Hotend thermistor reports fluctuating temperatures during PLA extrusion; print aborted.", "OPEN", -1, None),
        ("STUDENT", 1, "EQUIPMENT", "LB-101 Microscope 02",
         "40x objective lens has persistent smudge and coarse focus knob slips downward.", "OPEN", -2, None),
        ("INSTRUCTOR", 2, "EQUIPMENT", "LA-101 Workstation 04",
         "Power supply trips when booting; machine turns off before POST completes.", "IN_PROGRESS", -6, None),
        ("INSTRUCTOR", 5, "EQUIPMENT", "LB-201 Microcentrifuge",
         "Lid safety latch fails to release after spin cycle ends; requires manual override.", "IN_PROGRESS", -3, None),
        ("INSTRUCTOR", 10, "EQUIPMENT", "LC-401 HPLC System",
         "Pump A pressure fluctuates beyond baseline threshold during gradient run.", "OPEN", -2, None),
        ("STUDENT", 4, "EQUIPMENT", "LD-102 Oscilloscope 01",
         "Channel 2 vertical offset drifts ~150 mV after 15 minutes of warm-up.", "OPEN", -1, None),
        ("INSTRUCTOR", 12, "EQUIPMENT", "LD-301 Soldering Station 02",
         "Heating element fails to exceed 180 C despite dial set to 350 C.", "IN_PROGRESS", -5, None),
        ("INSTRUCTOR", 14, "EQUIPMENT", "LE-201 CO2 Laser Cutter",
         "Exhaust interlock reports low duct pressure; cutter stays locked in standby.", "IN_PROGRESS", -4, None),
        ("STUDENT", 9, "EQUIPMENT", "LE-301 Desktop CNC Mill",
         "Z-axis limit switch triggers falsely mid-homing sequence.", "OPEN", 0, None),
        ("INSTRUCTOR", 0, "EQUIPMENT", "LH-304 Interactive Display",
         "Touch overlay unresponsive in lower-right quadrant after firmware reboot.", "OPEN", -1, None),

        # Additional OPEN reports
        ("STUDENT", 0, "ROOM", "LH-205 Discussion Room",
         "One floor power outlet beside the roundtable is loose and trips the breaker.", "OPEN", 0, None),
        ("STUDENT", 12, "ROOM", "LA-202 Database Systems Lab",
         "Rear row ceiling LED strip flickers continuously during evening sessions.", "OPEN", -2, None),
        ("INSTRUCTOR", 7, "ROOM", "LB-402 Bioinformatics Lab",
         "HVAC thermostat stuck at 26 C; room gets warm during full-capacity labs.", "OPEN", -1, None),
        ("STUDENT", 18, "EQUIPMENT", "LA-302 Firewall Appliance",
         "Port 3 link LED does not illuminate when connecting known-good Cat6 patch cable.", "OPEN", -3, None),
        ("STUDENT", 22, "EQUIPMENT", "LE-102 SLA Printer 01",
         "Resin vat release film shows minor clouding along front edge; replacement needed.", "OPEN", 0, None),
        ("INSTRUCTOR", 9, "ROOM", "LC-201 Organic Chemistry Lab",
         "Eyewash station dust cap cracked and hinge spring is bent.", "OPEN", -1, None),

        # Additional IN_PROGRESS reports
        ("STUDENT", 1, "ROOM", "LH-104 Seminar Room",
         "Whiteboard marker tray cracked and projector remote missing battery cover.", "IN_PROGRESS", -7, None),
        ("STUDENT", 27, "EQUIPMENT", "LD-101 Bench Power Supply",
         "CH1 current limit potentiometer skips readings between 0.5 A and 1.2 A.", "IN_PROGRESS", -4, None),
        ("INSTRUCTOR", 3, "ROOM", "LA-301 Networking & Cisco Lab",
         "Patch panel labels for rack B ports 13-24 have peeled off and need reprinting.", "IN_PROGRESS", -5, None),
        ("STUDENT", 35, "ROOM", "LH-202 Lecture Hall",
         "Air conditioning condensation tray dripping slowly near row C aisle seat.", "IN_PROGRESS", -3, None),

        # RESOLVED reports (historical maintenance log)
        ("STUDENT", 0, "EQUIPMENT", "LA-201 Workstation 01",
         "Second monitor stayed blank after wake from sleep; replaced DisplayPort cable.", "RESOLVED", -18, -16),
        ("INSTRUCTOR", 0, "ROOM", "LA-201 Software Engineering Lab",
         "Door badge reader stopped chiming and failed to unlock after 18:00.", "RESOLVED", -15, -13),
        ("STUDENT", 1, "ROOM", "LB-101 General Biology Lab 1",
         "Sink 3 gooseneck faucet dripped steadily when fully closed; gasket replaced.", "RESOLVED", -14, -12),
        ("INSTRUCTOR", 1, "EQUIPMENT", "LB-101 Microscope 01",
         "LED illuminator dim even at maximum brightness; replaced power adapter.", "RESOLVED", -19, -17),
        ("INSTRUCTOR", 4, "EQUIPMENT", "LA-401 GPU Node 01",
         "System fan rattling loudly under training load; cleared dust and replaced rear fan.", "RESOLVED", -20, -18),
        ("STUDENT", 41, "ROOM", "LH-101 Main Auditorium",
         "Lapel mic pack #2 experienced static interference; re-paired wireless channel.", "RESOLVED", -12, -11),
        ("INSTRUCTOR", 8, "EQUIPMENT", "LC-101 Analytical Balance",
         "Level bubble drifted out of center; recalibrated with 200 g certified weight.", "RESOLVED", -16, -15),
        ("STUDENT", 50, "EQUIPMENT", "LE-101 Filament Dryer",
         "LCD backlight dimmed intermittently; reseated ribbon cable.", "RESOLVED", -11, -10),
        ("INSTRUCTOR", 11, "EQUIPMENT", "LD-101 Oscilloscope 01",
         "Probe compensation signal noisy on CH1; replaced defective BNC probe.", "RESOLVED", -13, -12),
        ("STUDENT", 63, "ROOM", "LH-406 Conference Hall",
         "Stage floor HDMI box faceplate bent; swapped faceplate and re-terminated jack.", "RESOLVED", -9, -8),
    ]
    reports = []
    for i, (role, user_idx, target_type, target_name, details, status, reported_offset, resolved_offset) in enumerate(entries):
        rep_day = today_dt + timedelta(days=reported_offset)
        reported_at = datetime(rep_day.year, rep_day.month, rep_day.day, 9 + (i % 9), (i * 11) % 60)
        resolved_at = None
        if status == "RESOLVED":
            res_day = today_dt + timedelta(days=resolved_offset)
            resolved_at = datetime(res_day.year, res_day.month, res_day.day, 15, (i * 13) % 60)
            updated_at = resolved_at
        elif status == "IN_PROGRESS":
            upd = reported_at + timedelta(hours=6)
            updated_at = min(upd, datetime(today_dt.year, today_dt.month, today_dt.day, 17, 0))
        else:
            updated_at = reported_at
        reports.append({
            "role": role,
            "user_index": user_idx,
            "target_type": target_type,
            "target_name": target_name,
            "details": details,
            "status": status,
            "reported_at": reported_at.isoformat(timespec="seconds"),
            "updated_at": updated_at.isoformat(timespec="seconds"),
            "resolved_at": resolved_at.isoformat(timespec="seconds") if resolved_at else None,
        })
    return reports


def main():
    rng = random.Random(20261227)
    today_dt = date.today()
    lecture_rooms = build_lecture_hall_rooms()
    labs = build_lab_buildings()
    rooms = lecture_rooms + labs
    equipment = build_equipment(rooms, rng)
    assignments = build_lab_assignments()
    reservations = build_reservations(rooms, equipment, today_dt, rng)
    fault_reports = build_fault_reports(today_dt)

    # Strip helper profile key before saving
    for room in rooms:
        room.pop("profile", None)

    payload = {
        "generated_for_date": today_dt.isoformat(),
        "rooms": rooms,
        "equipment": equipment,
        "lab_assignments": assignments,
        "reservations": reservations,
        "fault_reports": fault_reports,
    }
    target = Path("data/sample-campus.json")
    target.parent.mkdir(exist_ok=True)
    target.write_text(json.dumps(payload, indent=2) + "\n", encoding="utf-8")

    print(
        f"Prepared {len(lecture_rooms)} lecture rooms, {len(labs)} labs "
        f"({len(rooms)} total rooms), {len(equipment)} equipment items, "
        f"{len(assignments)} lab assignments, {len(reservations)} reservations, "
        f"and {len(fault_reports)} fault reports in {target}"
    )


if __name__ == "__main__":
    main()
