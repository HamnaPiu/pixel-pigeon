# Pixel Pigeon: information should not depend on a data plan

_Future Action Summit, Paris 2027 · theme "Beyond Goals: Youth Shaping 2030"_

> Fill every `[ ]` with a real value before publishing. Delete any line you cannot support.

## The problem
When mobile data is unaffordable or the network is down, people lose access to notes, forms, contacts and safety information, even when the person next to them already has the file. Floods and outages make this worse exactly when it matters most.

## What I built
Pixel Pigeon is a free, open-source Android app that sends a small file from one screen to another phone's camera as a stream of QR codes, with no internet, Bluetooth or server, and verifies every file by hash.

- Code: `[repository link]`
- Download: `[releases link]`
- Demo (60 s): `[video link]`

## How it works
```
 Phone A                          Phone B
 file → small pieces → ▦ ▦ ▦ …  ─camera→  collect → check → save
                        (loops until everything has arrived)
```

## What I tested
`[number]` people and `[number]` phone pairs.

| File | Success rate | Median time | Throughput |
|---|---|---|---|
| 20 KB | `[ ]` | `[ ]` | `[ ]` |
| 100 KB | `[ ]` | `[ ]` | `[ ]` |
| 500 KB | `[ ]` | `[ ]` | `[ ]` |

Honest limits: slow, small files only, Android only, needs a camera.

## Who it helped
- People who tried it: `[ ]`
- Session held: `[date, place, attendance]`
- "`[quote, with permission]`"

## SDG evidence
| SDG target | What in the project supports it | Proof |
|---|---|---|
| 9.c, access to ICT | File transfer with no network at all | Airplane-mode demo `[link]` |
| 10.2, inclusion of all | No data plan, no account, about 11 MB, Android 8.0+, Urdu interface | APK on Releases; test on `[low-end phone model]` |
| 11.5, people affected by disasters | Emergency note with contacts and meeting point | Screen in the app; `[session feedback]` |
| 13.1, climate resilience | Works when flood or heat strains networks | Intended use, not yet tested in an emergency |
| 4, quality education | Sharing notes without spending data | `[field-test result]` |

## How it reflects the summit's values
- **Youth leadership:** built by a young person for people around them. `[Add "and field-tested with N people" once true.]`
- **Inclusivity:** Urdu and English, screen-reader support, older phones, no cost.
- **Integrity and transparency:** open source, a privacy claim anyone can verify, only measured numbers.
- **Innovation:** a camera and a screen become a network.
- **Sustainability:** no servers to run or pay for, so it keeps working.

## What's next (plans, not achievements)
Fountain codes so missed pieces cost less time, an iPhone version, more languages, and partnering with a local volunteer or disaster-response group (SDG 17).
