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


