# Field tests

Real numbers only. Leave a cell empty rather than guess.

## How to run one
1. Phone A: **Self-test → Send 20 KB test** (then 100 KB, 500 KB), then **Release the pigeon**.
2. Phone B: **Catch the pigeon**, point at phone A.
3. On phone B tap **Copy results as text** and paste below.

Target: at least **10 people** and **3 phone pairs**, one with a low-end phone.

## Phones
| Phone model | Android | Role | Low-end? |
|---|---|---|---|
| Samsung SM-G996U | 15 | Receiver | No |
| Samsung Galaxy J7 Pro (SM-J730F) | _not yet recorded_ | Sender | Older phone (2017) |
| Google Pixel 7 Pro | 17 | Sender | No |
| Xiaomi Redmi 13C (23106RN0DA) | 15 | Receiver | Budget model |

## Transfers
| # | Sender | Receiver | Size | Speed (codes/s) | Piece bytes | Light | Distance | Success? | Time (s) | KB/s | If failed, why |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | SM-J730F | SM-G996U | 8.7 KB (video) | 15 | 500 | | | Yes, hash verified | 3.2 | 2.72 | |
| 2 | Pixel 7 Pro | Redmi 13C | 200.7 KB (JPG) | 6 | 500 | | | Yes, hash verified | 90.2 | 2.23 | |
| 3 | Pixel 7 Pro | Redmi 13C | 82 KB (2.03 MB photo, smaller copy) | 6 | 500 | | | Yes, hash verified | 35.4 | 2.32 | |
| 4 | Pixel 7 Pro | Redmi 13C | 47.2 KB (locked) | | 500 | | | Yes, hash verified | 18.3 | 2.57 | |
| 5 | Pixel 7 Pro | Redmi 13C | 217.8 KB (test.apk) | | 500 | | | Yes, hash verified | 98.6 | 2.21 | |

## Observations
- 2026-12-18, casual test: 3.85 MB photo, 6 codes/s, 500-byte pieces, indoors. In progress at 3%: 264 of 8063 pieces caught when the sender was at code 505 of 9071 (roughly 6 in 10 codes read). Estimated 25 min per full pass. Phone models not yet recorded.

- 2026-12-18: **failed transfer**, about 200 KB. Stuck near the end and never completed. Speed, phones and the number of pieces left not yet recorded. Later recalled by the tester: stopped at 99%, 199 of 207 pieces (version 0.1.0).

- 2026-12-18, version 0.2.0 (Pixel 7 Pro to Redmi 13C): a 200.7 KB JPG completed at 6 codes/s. This is a different phone pair from the failed transfer, so it does not by itself show that the failing setup is fixed.
- Locked file: two wrong passphrases were refused; the right one opened it, and the file name appeared only after unlocking.
- App warning: the warning text showed above **Save file** for `test.apk`. The confirmation pop-up after tapping **Save file** was not captured.
- Light and distance were not recorded for these transfers.

## Feedback
Ask each person: **"Would you use this when you had no internet?"** and **"What confused you?"**

| Person (initials) | Would use it? | What confused them | Quote permission? |
|---|---|---|---|
| RS | "Yes definitely i would" | "The changing sliders" | Yes |
| HH | "would definitely use this with no internet available." | "The QR code rapidly growing and loading up to a particular point and why was there a pause button? What does that button do?" | Yes |
| SN | Yes | Nothing | Yes |
| AK-1 | Yes | Nothing; said it is very simple to use | Yes |
| AA | "Yes, I would use it" | "The only thing rhat confused me in the beginning was the piece size option, but I got to understand it later." | Yes |
| AK-2 | "Yes, I'd use it without internet. It's efficient for sharing important notes without the internet." | "Nothing was confusing, the instructions were provided." | Yes |
| HA | "I'll most prolly use it bcz of insane internet issues in my uni." | "I got confused on downloading the apk on iphone." | |
| MZ | "definitely yes" | "the barcode part confused me for a sec (but i figured out how it works)". Also said "it was actually fun to use" | |
| OA | "Yes since it's helpful with small files over no network." | "Nothing, it was really easy to figure out" | Yes |
| AR | "Yes, it's good for small files" | "No it had an easy interface" | Yes |

## Community session
- Date and place:
- Attendance:
- Photo consent obtained:
- What people said:

## Pasted reports
```
2026-12-18
Pixel Pigeon 0.1.0
Receiver: samsung SM-G996U, Android 15
File: hello.mp4 (8870 bytes, sent 7379 bytes, gzip, none)
Pieces: 15 of 500 bytes
Time: 3.2 s
Throughput: 2.72 KB/s
Repeated reads: 38
Result: verified (SHA-256 match)
```

```
2026-12-18
Pixel Pigeon 0.2.0
Receiver: Xiaomi 23106RN0DA, Android 15
File: IMG-20260421-WA0068.jpg (205527 bytes, sent 204118 bytes, gzip)
Pieces: 409 of 500 bytes
Time: 90.2 s
Throughput: 2.23 KB/s
Repeated reads: 544
Result: verified (SHA-256 match)
```

```
2026-12-18
Pixel Pigeon 0.2.0
Receiver: Xiaomi 23106RN0DA, Android 15
File: PXL_20261218_063242277-small.jpg (84119 bytes, sent 83907 bytes, gzip)
Pieces: 168 of 500 bytes
Time: 35.4 s
Throughput: 2.32 KB/s
Repeated reads: 203
Result: verified (SHA-256 match)
```

```
2026-12-18
Pixel Pigeon 0.2.0
Receiver: Xiaomi 23106RN0DA, Android 15
File: (locked) (48305 bytes, sent 44422 bytes, aes-gcm)
Pieces: 89 of 500 bytes
Time: 18.3 s
Throughput: 2.57 KB/s
Repeated reads: 98
Result: verified (SHA-256 match)
```

```
2026-12-18
Pixel Pigeon 0.2.0
Receiver: Xiaomi 23106RN0DA, Android 15
File: test.apk (222994 bytes, sent 211777 bytes, gzip)
Pieces: 424 of 500 bytes
Time: 98.6 s
Throughput: 2.21 KB/s
Repeated reads: 446
Result: verified (SHA-256 match)
```
