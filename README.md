# 🏙️ پلاتفۆرمی شارستانی زیرەک
## Smart City Complaint Management Platform

> سیستەمی کامل بۆ بەڕێوەبردنی سکاڵاکانی هاوڵاتیان - ئامادەکراوی حکومەتی

---

## 📋 تەواوکردنی پرۆژە

### تەکنەلۆژیاکان

| بەش | تەکنەلۆژیا |
|-----|------------|
| Backend | Java 17 + Spring Boot 3.2.2 |
| ئامنایەتی | Spring Security + JWT |
| داتابەیس | MySQL 8 |
| Frontend | HTML5 + Bootstrap 5 + JavaScript |
| نەخشە | Leaflet.js + OpenStreetMap |
| PWA | Service Worker + Web App Manifest |

---

## 🚀 دامەزراندن و جێبەجێکردن

### 1. پێشمەرجەکان

- **Java 17 SDK** - [بارکردن](https://adoptium.net/)
- **Maven 3.6+** - [بارکردن](https://maven.apache.org/)
- **MySQL 8** یان **XAMPP**

### 2. دامەزراندنی داتابەیس

MySQL یان XAMPP بکەرەوە و ئەم فەرمانە جێبەجێ بکە:

```sql
CREATE DATABASE smart_city_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### 3. ڕێکخستنی `application.properties`

فایلی `src/main/resources/application.properties` دەگشێ:

```properties
spring.datasource.username=root
spring.datasource.password=        # پاسۆردی MySQL دابنێ
```

### 4. بناکردن و جێبەجێکردن

```bash
# چوونە ناو پۆشەی پرۆژە
cd smart-city-platform

# بناکردن
mvn clean package -DskipTests

# جێبەجێکردن
java -jar target/platform-0.0.1-SNAPSHOT.jar
```

یان بە Maven سەرەکی:
```bash
mvn spring-boot:run
```

### 5. کردنەوەی وێبسایت

کردنەوەی ئەم ناونیشانە لە گەڕەکی:
```
http://localhost:8080
```

---

## 👥 ڕۆڵەکان و مافەکان

| ڕۆڵ | تکایە | مافەکان |
|-----|-------|---------|
| 🏠 **CITIZEN** | هاوڵاتی | پێشکەشکردنی سکاڵا، بینینی سکاڵاکانی خۆی |
| 👔 **EMPLOYEE** | کارمەند | بینینی سکاڵاکانی دیاریکراو، نوێکردنەوەی ستاتوس |
| 👑 **MANAGER** | بەڕێوەبەر | بینینی هەموو سکاڵاکان، دیاریکردنی کارمەند |
| ⚡ **SUPER_ADMIN** | ئەدمینی گشتی | هەموو مافەکان + بەڕێوەبردنی بەشەکان |

---

## 🔗 API Endpoints

### دەستنیشانکردن (Auth)
```
POST /api/auth/login       - چوونەژوورەوە
POST /api/auth/signup      - تۆمارکردن
POST /api/auth/register    - تۆمارکردن (کۆن)
```

### سکاڵاکان (Complaints)
```
POST   /api/complaints                    - پێشکەشکردنی سکاڵا [CITIZEN]
GET    /api/complaints/my                 - سکاڵاکانی خۆم [CITIZEN]
GET    /api/complaints/assigned           - سکاڵاکانی دیاریکراو [EMPLOYEE]
GET    /api/complaints/all                - هەموو سکاڵاکان [MANAGER/ADMIN]
PUT    /api/complaints/{id}/status        - نوێکردنەوەی ستاتوس
PUT    /api/complaints/{id}/assign        - دیاریکردنی کارمەند [MANAGER/ADMIN]
GET    /api/complaints/stats              - ئامارەکان
GET    /api/complaints/employees          - لیستی کارمەندان [MANAGER/ADMIN]
```

### بەشەکان (Departments)
```
GET    /api/departments                   - لیستی بەشەکان
POST   /api/departments                   - زیادکردنی بەش [SUPER_ADMIN]
DELETE /api/departments/{id}              - سڕینەوەی بەش [SUPER_ADMIN]
```

---

## 📱 PWA - دامەزراندن وەک ئەپ

بەشێوەی ئەپی نەیتیڤ دادەمەزرێت:
1. سایتەکە لە Chrome یان Edge کردنەوە
2. ئایکۆنەکە لە ناو بار کلیک بکە
3. "دامەزراندن" هەڵبژێرە

---

## 📁 پێکهاتەی پرۆژە

```
smart-city-platform/
├── src/main/java/com/smartcity/platform/
│   ├── controller/
│   │   ├── AuthController.java         ← دەستنیشانکردن
│   │   ├── ComplaintController.java    ← بەڕێوەبردنی سکاڵا
│   │   └── DepartmentController.java  ← بەشەکان
│   ├── model/
│   │   ├── User.java                   ← مۆدێلی کاربەر
│   │   ├── Complaint.java              ← مۆدێلی سکاڵا
│   │   ├── Department.java             ← مۆدێلی بەش
│   │   └── Role.java                   ← ئینامی ڕۆڵ
│   ├── repository/
│   │   ├── UserRepository.java
│   │   ├── ComplaintRepository.java
│   │   └── DepartmentRepository.java
│   ├── security/
│   │   ├── WebSecurityConfig.java      ← ڕێکخستنی ئامنایەتی
│   │   ├── JwtUtils.java               ← بەکارهێنانی JWT
│   │   ├── AuthTokenFilter.java        ← فیلتەری توکن
│   │   └── UserDetailsServiceImpl.java
│   └── dto/
│       ├── LoginRequest.java
│       └── RegisterRequest.java
└── src/main/resources/
    ├── application.properties          ← ڕێکخستنەکان
    └── static/
        ├── index.html                  ← پەیجی چوونەژوورەوە
        ├── dashboard.html              ← داشبۆرد
        ├── app.js                      ← لۆجیکی فرۆنتئێند
        ├── style.css                   ← ستایل
        ├── sw.js                       ← Service Worker
        └── manifest.json              ← PWA Manifest
```

---

## 🔒 تێبینیەکانی ئامنایەتی

- پاسۆردەکان بە BCrypt هاش دەکرێن
- JWT Token بە 24 کاتژمێر تەمەنی هەیە
- SUPER_ADMIN ناتوانرێت بە تۆمارکردنی ئاسایی دروستبکرێت
- هەموو ئەندپۆینتی پارێزراوەکان هێشتا JWT پێویستیان هەیە

---

## 🛠️ پەرەسەندنی داهاتوو

- [ ] پێوەندی ئیمەیڵ بۆ ئاگاداری سکاڵا
- [ ] ئامارە گرافیکییەکان (Chart.js)
- [ ] ئەپی مۆبایل (Android/iOS)
- [ ] ناردنی SMS
- [ ] ئەندپۆینتی ئەدمین بۆ بەڕێوەبردنی کاربەران
