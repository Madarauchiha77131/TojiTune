"""TojiTune lifetime entitlements. Serve on loopback behind a rate-limited HTTPS proxy."""
import email.policy, email.utils, imaplib, json, os, re, sqlite3, ssl, sys, time, threading
from email.parser import BytesParser
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from decimal import Decimal
from hashlib import sha256

DB = os.getenv("TOJI_DB", "buyers.sqlite")
UPI = os.getenv("TOJI_UPI", "Samar-madarauchiha@fam")
PRICE = int(os.getenv("PRICE_INR", "50"))
assert PRICE > 0 and re.fullmatch(r"[\w.-]+@[\w.-]+", UPI)
env = os.environ
healthy = 0

def init():
    with sqlite3.connect(DB) as db:
        db.executescript("""
        CREATE TABLE IF NOT EXISTS receipts(utr TEXT PRIMARY KEY, amount INTEGER, paid INTEGER, payer TEXT);
        CREATE TABLE IF NOT EXISTS orders(account TEXT PRIMARY KEY, buyer TEXT, created INTEGER, amount INTEGER, utr TEXT UNIQUE);
        CREATE TABLE IF NOT EXISTS buyers(account TEXT PRIMARY KEY, buyer TEXT, paid INTEGER, amount INTEGER, utr TEXT UNIQUE, payer TEXT, expiry TEXT DEFAULT 'Lifetime');
        """)

def parse(raw):
    msg = BytesParser(policy=email.policy.default).parsebytes(raw)
    sender = env["PAYMENT_FROM"].lower()
    if len(msg.get_all("From", [])) != 1 or email.utils.parseaddr(str(msg["From"]))[1].lower() != sender:
        return
    auth = str(msg.get("Authentication-Results", ""))
    domain = re.escape(sender.split("@")[1])
    if not (auth.startswith("mx.google.com;") and
            re.search(r"\bdmarc=pass[^;]*header.from="+domain+r"(?=[;\s]|$)", auth, re.I) and
            re.search(r"\bdkim=pass[^;]*header.i=@"+domain+r"(?=[;\s]|$)", auth, re.I)):
        return
    part = msg.get_body(preferencelist=("plain",))
    if not part or str(msg.get("Subject")) != env["CREDIT_SUBJECT"]:
        return
    match = re.fullmatch(env["CREDIT_PATTERN"], part.get_content().strip(), re.S)
    if not match:
        return
    fields = match.groupdict()
    if fields["upi"].lower() != UPI.lower() or not re.fullmatch("[0-9]{12}", fields["utr"]):
        return
    amount = Decimal(fields["amount"].replace(",", ""))
    if amount != PRICE:
        return
    paid = int(email.utils.parsedate_to_datetime(str(msg["Date"])).timestamp())
    if not time.time()-86400 <= paid <= time.time()+120:
        return
    return fields["utr"], PRICE, paid, fields.get("payer", "")

def poll():
    global healthy
    while True:
        try:
            with imaplib.IMAP4_SSL("imap.gmail.com", ssl_context=ssl.create_default_context(), timeout=20) as mailbox:
                mailbox.login(env["GMAIL"], env["GMAIL_APP_PASSWORD"])
                mailbox.select("INBOX", readonly=True)
                status, ids = mailbox.uid("search", None, "FROM", '"'+env["PAYMENT_FROM"]+'"', "SINCE", time.strftime("%d-%b-%Y",time.gmtime(time.time()-86400)))
                if status != "OK": raise RuntimeError()
                for uid in ids[0].split()[-100:]:
                    result, data = mailbox.uid("fetch", uid, "(BODY.PEEK[])")
                    if result != "OK": continue
                    try:
                        receipt = parse(data[0][1])
                    except (ValueError, ArithmeticError, TypeError, LookupError):
                        continue
                    if receipt:
                        with sqlite3.connect(DB) as db:
                            db.execute("INSERT OR IGNORE INTO receipts VALUES(?,?,?,?)", receipt)
            healthy = time.time()
        except Exception as exc:
            print("Mailbox unavailable", type(exc).__name__, flush=True)
        time.sleep(30)

def handle(token, request):
    if not re.fullmatch("[0-9a-f]{64}",token): raise ValueError()
    account = sha256(token.encode()).hexdigest()
    now = int(time.time())
    with sqlite3.connect(DB) as db:
        db.execute("BEGIN IMMEDIATE")
        db.execute("DELETE FROM orders WHERE created < ?", (now-86400,))
        db.execute("DELETE FROM receipts WHERE paid < ?", (now-86400,))
        if db.execute("SELECT 1 FROM buyers WHERE account=?", (account,)).fetchone():
            return dict(active=True)
        ready = now-healthy < 120
        if "buyer" in request:
            name = request["buyer"].strip()
            if not ready or not 1 <= len(name) <= 80: raise ValueError()
            db.execute("INSERT OR IGNORE INTO orders VALUES(?,?,?,?,NULL)", (account,name,now,PRICE))
        if "utr" in request:
            utr = request["utr"]
            if not re.fullmatch("[0-9]{12}", utr): raise ValueError()
            if db.execute("SELECT 1 FROM buyers WHERE utr=?", (utr,)).fetchone(): raise ValueError()
            db.execute("UPDATE orders SET utr=? WHERE account=?", (utr,account))
        db.execute("""INSERT OR IGNORE INTO buyers(account,buyer,paid,amount,utr,payer)
            SELECT account,buyer,paid,r.amount,r.utr,payer FROM orders o JOIN receipts r
            ON o.utr=r.utr AND o.amount=r.amount AND r.paid>=o.created
            WHERE account=?""", (account,))
        if db.execute("SELECT changes()").fetchone()[0]:
            db.execute("DELETE FROM orders WHERE account=?", (account,))
            return dict(active=True)
        order = db.execute("SELECT utr FROM orders WHERE account=?", (account,)).fetchone()
        return dict(active=False,ready=ready,price=PRICE,upi=UPI,ordered=bool(order),pending=bool(order and order[0]))

class Handler(BaseHTTPRequestHandler):
    def do_POST(self):
        try:
            size = int(self.headers["Content-Length"])
            if self.path != "/premium" or not 0 < size <= 1024: raise ValueError()
            body = json.loads(self.rfile.read(size))
            if not isinstance(body,dict): raise ValueError()
            result = handle(self.headers.get("Authorization","").removeprefix("Bearer "),body)
        except (ValueError,TypeError,AttributeError,sqlite3.IntegrityError):
            self.send_error(400)
            return
        data = json.dumps(result).encode()
        self.send_response(200)
        self.send_header("Content-Type","application/json")
        self.send_header("Content-Length",str(len(data)))
        self.send_header("Cache-Control","no-store")
        self.end_headers()
        self.wfile.write(data)

if __name__ == "__main__":
    os.umask(0o077)
    init()
    if sys.argv[1:] == ["admin"]:
        with sqlite3.connect(DB) as db:
            db.row_factory = sqlite3.Row
            for row in db.execute("SELECT buyer,payer,datetime(paid,'unixepoch') AS utc,amount,utr,expiry FROM buyers ORDER BY paid DESC"):
                print(json.dumps(dict(row)))
            print("Total premium INR",db.execute("SELECT coalesce(sum(amount),0) FROM buyers").fetchone()[0])
    else:
        for key in ("GMAIL","GMAIL_APP_PASSWORD","PAYMENT_FROM","CREDIT_SUBJECT","CREDIT_PATTERN"):
            if not env.get(key): sys.exit("Missing "+key)
        assert {"upi","amount","utr"} <= re.compile(env["CREDIT_PATTERN"]).groupindex.keys()
        threading.Thread(target=poll,daemon=True).start()
        ThreadingHTTPServer(("127.0.0.1",8090),Handler).serve_forever()
