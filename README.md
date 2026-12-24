# 🏠 LoyaltyHome

Plugin set home សម្រាប់ server **LoyaltyMC** ដែលចំនួន home កើនតាមកម្រិត LoyaltyUP។

## ✨ លក្ខណៈពិសេស

- Home ច្រើន មានឈ្មោះផ្សេងៗគ្នា
- ចំនួន home តាមកម្រិត LoyaltyUP
- រង់ចាំ 5 វិនាទី ជាមួយ effect ភ្លើងវិល រាប់ថយក្រោយ និងសំឡេង
- Cooldown 10 នាទី ក្រោយ teleport ជោគជ័យ
- បោះបង់ពេលអ្នកលេងដើរ ឬរងរបួស
- កែការកំណត់ក្នុង `config.yml` ដោយមិនប៉ះកូដ

## 📋 តម្រូវការ

- Paper **1.21.11**
- Java **21**
- **LoyaltyUP** (មិនដាក់ក៏បាន តែអ្នកលេងទាំងអស់នឹងស្ថិតនៅ Level 1)

## 📥 ការដំឡើង

1. ចូល **Actions** ក្នុង repository នេះ ហើយបើក build ដែលជោគជ័យ ✅
2. ទាញយក **LoyaltyHome** រួចពន្លាយ `.zip`
3. ដាក់ `LoyaltyHome-1.0.jar` ក្នុង folder `plugins`
4. Restart server

> ⚠️ បើមាន EssentialsX ឬ plugin home ផ្សេង command អាចជាន់គ្នា។

## 💬 Commands

| Command | ការងារ | អ្នកប្រើ |
|---|---|---|
| `/sethome [ឈ្មោះ]` | រក្សាទុកទីតាំង home | អ្នកលេងទាំងអស់ |
| `/home [ឈ្មោះ]` | ត្រឡប់ទៅ home | អ្នកលេងទាំងអស់ |
| `/delhome [ឈ្មោះ]` | លុប home | អ្នកលេងទាំងអស់ |
| `/homes` | មើលបញ្ជី home | អ្នកលេងទាំងអស់ |
| `/lhreload` | ផ្ទុក `config.yml` ឡើងវិញ | OP (`loyaltyhome.admin`) |

បើមិនដាក់ឈ្មោះ ឈ្មោះ home គឺ `home`។ ឈ្មោះប្រើបានតែ `a-z`, `0-9` និង `_` (មិនលើស 16 តួ)។

## ⚙️ ការកំណត់

ហ្វាល់ `plugins/LoyaltyHome/config.yml`៖

```yaml
warmup-seconds: 5
cooldown-seconds: 600
cancel-on-move: true
cancel-on-damage: true

homes-per-level:
  1: 1
  2: 2
  3: 3
  5: 5
  10: 10
```

ក្នុង `homes-per-level` ខាងឆ្វេងជាកម្រិត ខាងស្ដាំជាចំនួន home។ ឧទាហរណ៍ Level 4 ទទួលបាន 3 home ដូច Level 3។

កែរួច វាយ `/lhreload`។

## 🔑 Permission

| Permission | ការងារ |
|---|---|
| `loyaltyhome.admin` | ប្រើ `/lhreload` |
| `loyaltyhome.bypass` | រំលង cooldown |

## 💾 ទិន្នន័យ

Home និង cooldown រក្សាទុកក្នុង `plugins/LoyaltyHome/data.yml`។ កុំលុបហ្វាល់នេះ។
