# RSA Secret Messenger

Portfolio assignment **Opgave 1: RSA Secret Messenger**.
Alice sends Bob a secret message, and Eva listens on the network. The app shows every step:
Bob makes his keys, Alice encrypts, Eva intercepts, and Bob decrypts.

All RSA calculations run in **Java** with our own algorithms. The web page only draws the results.

## Run it

```powershell
.\run.ps1
```

Or run `server.MessengerServer` in IntelliJ. The browser opens at **http://localhost:8080** (stop with Ctrl+C).

Tests: right-click `src/test/java` in IntelliJ → *Run All Tests* (or `mvn test`).

## How to use it

1. **Bob** chooses p, q and e and clicks *Generate keys*. All values are shown: p, q, n, φ(n), e and d.
2. Bob clicks *Send public key to Alice*. A 🔑 travels to Alice. Eva sees it too, and that is fine.
3. **Alice** writes a message and clicks *Encrypt and send*. The table shows each character → number m → cipher c.
4. The ✉️ travels across the network. **Eva** intercepts it. She sees the cipher numbers next to the original (blurred), but she cannot read them.
5. **Bob** clicks *Decrypt with private key* and gets the original message back.

Extra things to try:

- **Click any table row** to see the Square-and-Multiply calculation step by step (like slide 17).
- *What if Bob uses a wrong private key?* gives nonsense. It starts with e instead of d (slide 22).
- *Try to crack it* lets Eva factor n with trial division, rebuild d and read the message. This works because the primes are small.
- Choose p = 11, q = 13 and write "ø": Alice gets an error, because 248 is not smaller than n = 143.

## How it is built

```
Browser (web/)                 Java
index.html, app.js   ──HTTP──▶  server/MessengerServer   (receives the request, answers in JSON)
  only draws                          │
                                      ▼
                               messenger/Alice, Bob, Eva  (who knows what)
                                      │
                                      ▼
                               rsa/SimpleRsa, ...          (the algorithms)
```

The algorithms do not know about the UI, and the UI contains no RSA calculations.
The server uses Java's built-in `HttpServer`, so the project needs no libraries.

| File | Contents |
|---|---|
| [rsa/SimpleRsa.java](src/main/java/rsa/SimpleRsa.java) | Our RSA from the course: `generateKeys`, `isPrime`, `gcd`, `modInverse` (extended Euclid), `modPow` (Square-and-Multiply), `encrypt`, `decrypt` |
| [rsa/PublicKey.java](src/main/java/rsa/PublicKey.java) | (n, e). It can encrypt, but not decrypt |
| [rsa/TextCodec.java](src/main/java/rsa/TextCodec.java) | Text ⇄ Unicode code points |
| [rsa/Factorizer.java](src/main/java/rsa/Factorizer.java) | Trial division, used for Eva's attack |
| [rsa/ModPowTrace.java](src/main/java/rsa/ModPowTrace.java) | The modPow loop, with each iteration recorded for the step-by-step view |
| [messenger/Alice.java](src/main/java/messenger/Alice.java) | Encrypts a message. She only gets Bob's `PublicKey` |
| [messenger/Bob.java](src/main/java/messenger/Bob.java) | Makes the keys, keeps d, decrypts (also with a wrong key) |
| [messenger/Eva.java](src/main/java/messenger/Eva.java) | Gets only the public key and the cipher. Factors n → p, q → φ(n) → d |
| [server/MessengerServer.java](src/main/java/server/MessengerServer.java) | `main`. One small method per button in the UI |
| [server/Json.java](src/main/java/server/Json.java) | Tiny JSON writer |
| [web/](web/) | `index.html`, `style.css`, `app.js` |

### Changes from the course version of SimpleRsa

- `modInverse` is now our own **extended Euclid** instead of `BigInteger.modInverse`.
- `isPrime` is our own **trial division** instead of `BigInteger.isProbablePrime`.
- New getters for p, q and φ(n), so the UI can show them, and `getPublicKey()`.
- `gcd` and `modPow` are the same as before.

## Requirements

| Requirement | Where |
|---|---|
| 1. Bob generates a key pair. p, q, n, φ(n), e and d are shown | Bob's card · `Bob.generateKeys` → `SimpleRsa.generateKeys` |
| 2. Alice writes, receives the public key, encrypts and sends | Alice's card · `Alice.encrypt(message, PublicKey)` |
| 3. Eva sees the cipher and the public key, not d. Original vs. cipher is shown | Eva's card · `Eva` only gets `PublicKey` + cipher |
| 4. Bob receives, decrypts with d and sees the message | Bob's inbox · `Bob.decrypt` |
| 5. Alice, Bob and Eva are drawn, and the process can be followed | Step bar at the top + the three cards |
| Own algorithms, Java, UI kept separate | `rsa/` has no UI code. `web/` has no RSA maths |
| Tests | 43 JUnit tests, see below |

Optional extras: ✅ animation of the key and the message · ✅ history · ✅ wrong private key ·
✅ step-by-step calculation · ✅ Eva cracks small keys (Opgave 3 from the slides) · ⬜ two-way messages

## Tests

| Test class | What it checks |
|---|---|
| [SimpleRsaTest](src/test/java/rsa/SimpleRsaTest.java) | gcd values (slide 25), keys (143, 7) / (143, 103), invalid p/q/e, the modPow table from slide 18, all m from 0 to 142, edge cases 0, 1 and 142, values outside [0, n), decrypting with e gives 126 (slide 22). Our `modInverse` and `modPow` are compared with `BigInteger` |
| [HelpersTest](src/test/java/rsa/HelpersTest.java) | The trace of 3¹³ mod 17 matches slide 17. 48¹⁰³ takes 7 iterations (slide 20). Factoring 55, 143 and 3233. Text ⇄ numbers |
| [MessengerTest](src/test/java/messenger/MessengerTest.java) | The whole story: Bob reads exactly what Alice wrote, the network does not show the text, a wrong key gives nonsense, Eva cracks n = 3233 and finds the same d |

## Reflection

**Why do we turn text into numbers?** RSA is maths on numbers (c = mᵉ mod n). Each character becomes its Unicode code point.

**Why must each code point be smaller than n?** All calculations are mod n, so the result is always 0 … n − 1.
If m ≥ n, then m and m − n encrypt to the same cipher, and Bob cannot tell them apart.
With n = 143, "ø" (248) does not fit. With n = 3233 it does, but "€" (8364) and emojis do not.

**Why do equal letters give equal ciphers?** Textbook RSA is deterministic: same m, same key, same c.
In the demo, the three spaces in "Vi mødes kl. 14" all become 1992.
So Eva can count letter frequencies without knowing the key.

**Is this safe in practice? No:**
- The primes are tiny. Eva factors n = 3233 in 52 attempts.
- Encrypting one character at a time works like a substitution cipher.
- There is no random padding. Real systems use RSA-OAEP (RFC 8017) and numbers with about 617 digits.
- Real systems usually encrypt only a symmetric key (AES) with RSA.

**Complexity:**

| Operation | Cost |
|---|---|
| `gcd` / `modInverse` | O(log φ(n)) division steps |
| `modPow` | O(log e) multiplications. d = 2753 has 12 bits, so 12 iterations instead of 2753 |
| Encrypting a text of k characters | O(k · log e) |
| Eva's trial division | O(√n). Fine for n = 3233, impossible for a real 2048-bit n |
