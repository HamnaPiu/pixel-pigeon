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

## Transfers
| # | Sender | Receiver | Size | Speed (codes/s) | Piece bytes | Light | Distance | Success? | Time (s) | KB/s | If failed, why |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | SM-J730F | SM-G996U | 8.7 KB (video) | 15 | 500 | | | Yes, hash verified | 3.2 | 2.72 | |

## Observations
- 2026-12-18, casual test: 3.85 MB photo, 6 codes/s, 500-byte pieces, indoors. In progress at 3%: 264 of 8063 pieces caught when the sender was at code 505 of 9071 (roughly 6 in 10 codes read). Estimated 25 min per full pass. Phone models not yet recorded.

- 2026-12-18: **failed transfer**, about 200 KB. Stuck near the end and never completed. Speed, phones and the number of pieces left not yet recorded.

## Feedback
Ask each person: **"Would you use this when you had no internet?"** and **"What confused you?"**

| Person (initials) | Would use it? | What confused them | Quote permission? |
|---|---|---|---|
| | | | |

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
