import json
import datetime

PWD = "govt123"
MAX = 3

df = "tollrecords.json"
pf = "tollpasses.json"

rates = {
    "car": 50,
    "bus": 100,
    "truck": 150,
    "bike": 20,
    "rickshaw": 35
}

fees = {
    "car": 10000,
    "bus": 20000,
    "truck": 30000,
    "bike": 4000,
    "rickshaw": 7000
}

DAYS = 365

exempt = {
    "2": ("Army personnel", "Exempt - Army"),
    "3": ("High-ranking govt officer", "Exempt - Govt officer")
}

recs = []
passes = {}
daily = {}


def fmt(x):
    return f"{x:g}"


def login():
    for i in range(MAX):
        if input("Enter password: ") == PWD:
            return True
        left = MAX - i - 1
        if left:
            print("Wrong password.", left, "attempt(s) left.")
    print("Too many wrong attempts. Access denied.")
    return False


def load():
    global recs, passes
    try:
        with open(df, "r") as f:
            recs = json.load(f)
    except (FileNotFoundError, json.JSONDecodeError):
        recs = []

    try:
        with open(pf, "r") as f:
            passes = json.load(f)
    except (FileNotFoundError, json.JSONDecodeError):
        passes = {}

    for r in recs:
        if r.get("cat", "Regular") in ("Regular", "Half toll"):
            daily[(r["vn"], r["date"])] = True


def save():
    with open(df, "w") as f:
        json.dump(recs, f, indent=2)
    with open(pf, "w") as f:
        json.dump(passes, f, indent=2)


def showrates():
    print("\nVehicle | Toll | Yearly Pass")
    for v, r in rates.items():
        print(v.title(), "| Rs.", r, "| Rs.", fees[v])
    print("\nSame vehicle again on the same day pays half toll.")
    print("A yearly pass makes tolls free for", DAYS, "days.")
    print("Army personnel and high-ranking govt officers pay no toll")
    print("when department and card number are entered.")


def travel(vn, day):
    return (vn, day) in daily


def activepass(vn, day):
    p = passes.get(vn)
    if p and p["expires"] >= day:
        return p
    return None


def asktype(opts):
    names = "/".join(opts)
    vt = input("Enter vehicle type (" + names + "): ").strip().lower()
    while vt not in opts:
        print("Invalid vehicle type!")
        vt = input("Enter vehicle type (" + names + "): ").strip().lower()
    return vt


def askreq(msg):
    val = input(msg).strip()
    while not val:
        print("This field is required.")
        val = input(msg).strip()
    return val


def toll():
    vn = input("Enter vehicle number: ").strip().upper()
    if not vn:
        print("Vehicle number is required.")
        return

    vt = asktype(rates)

    print("\nCategory:")
    print("1. Regular")
    print("2. Army personnel")
    print("3. High-ranking govt officer")

    cat = input("Enter category (1-3, default 1): ").strip() or "1"
    while cat not in ("1", "2", "3"):
        print("Invalid category!")
        cat = input("Enter category (1-3, default 1): ").strip() or "1"

    now = datetime.datetime.now()
    day = now.date().isoformat()
    ts = now.strftime("%Y-%m-%d %H:%M:%S")
    base = rates[vt]
    dept = card = ""

    if cat in exempt:
        title, label = exempt[cat]
        dept = askreq("Enter department / unit: ")
        card = askreq("Enter card number: ").upper()
        amt, catlabel = 0, label
        print("\nNo toll -", title, "exemption.")

    elif activepass(vn, day):
        amt, catlabel = 0, "Yearly pass"
        print("\nNo toll - yearly pass valid until", passes[vn]["expires"])

    elif travel(vn, day):
        amt, catlabel = base / 2, "Half toll"
        print("\nVehicle already traveled today - half toll applies.")

    else:
        amt, catlabel = base, "Regular"

    rec = {
        "vn": vn,
        "vt": vt,
        "amt": amt,
        "cat": catlabel,
        "dept": dept,
        "card": card,
        "date": day,
        "timestamp": ts
    }

    recs.append(rec)

    if catlabel in ("Regular", "Half toll"):
        daily[(vn, day)] = True

    save()
    print("\nToll collected: Rs.", fmt(amt), "from", vn, "(", vt, ") at", ts)


