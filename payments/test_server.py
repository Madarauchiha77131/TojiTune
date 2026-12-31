import os, tempfile, time, unittest, sqlite3
from email.utils import formatdate
import server as s

class Tests(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        s.DB = tmp.name + '/db'
        s.init()
        s.healthy = time.time()
        os.environ.update(PAYMENT_FROM="notify@sample.invalid", CREDIT_SUBJECT="Received",
            CREDIT_PATTERN=r"Received INR (?P<amount>[0-9.]+) at (?P<upi>\S+) UTR (?P<utr>[0-9]+)")
        self.mail = f"""From: notify@sample.invalid
Date: {formatdate()}
Subject: Received
Authentication-Results: mx.google.com; dkim=pass header.i=@sample.invalid; dmarc=pass header.from=sample.invalid

Received INR 50.00 at {s.UPI} UTR 123456789012""".encode()

    def test_email(self):
        self.assertEqual(s.parse(self.mail)[:2], ('123456789012',50))
        for a,b in [(b'50.00',b'49.00'),(b'dkim=pass',b'dkim=fail'),(b'dmarc=pass',b'dmarc=fail'),
                (b'Received',b'Debited'),(s.UPI.encode(),b'other@bank'),(b'notify@',b'fake@')]:
            self.assertIsNone(s.parse(self.mail.replace(a,b)))

    def test_lifetime(self):
        key='a'*64
        claim=dict(utr='123456789012')
        s.handle(key,dict(buyer='test'))
        self.assertFalse(s.handle(key,claim)['active'])
        with sqlite3.connect(s.DB) as db:
            db.execute("INSERT INTO receipts VALUES(?,?,?,?)", (claim['utr'],50,int(time.time()),''))
        self.assertTrue(s.handle(key,{})['active'])
        self.assertTrue(s.handle(key,{})['active'])
        with self.assertRaises(ValueError): s.handle('b'*64,claim)
        with sqlite3.connect(s.DB) as db:
            self.assertEqual(db.execute("SELECT sum(amount),expiry FROM buyers").fetchone(),(50,'Lifetime'))

    def test_old_or_wrong_amount(self):
        for n,(amount,age) in enumerate([(49,0),(50,3600)]):
            key=str(n)*64
            utr=str(n)*12
            s.handle(key,dict(buyer="test"))
            with sqlite3.connect(s.DB) as db:
                db.execute("INSERT INTO receipts VALUES(?,?,?,?)",(utr,amount,int(time.time())-age,''))
            self.assertFalse(s.handle(key,dict(utr=utr))['active'])
