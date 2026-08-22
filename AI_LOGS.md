# AI Development Log (Simple-Issue-Tracker-API)

บันทึกเหตุการณ์สำคัญ บทเรียน และการแก้ปัญหาจากการพัฒนา API ด้วยระบบ AI Pair Programming

---

### รายการที่ 1

| หัวข้อ | รายละเอียด |
|---|---|
| **Prompt ที่ใช้ (สรุป)** | กำหนด Dependencies สำหรับ `kotlinx.serialization` และ `StatusPages` ใน `build.gradle.kts` |
| **AI ตอบผิด / น่าสงสัยตรงไหน** | ในตอนแรกเรียกใช้ `ktorLibs.server.serialization.kotlinx.json` และ `ktorLibs.server.status.pages` ซึ่งใน Version Catalog ของ Ktor 3.5.0 ไม่มี Accessor ชื่อนี้ ทำให้เกิดข้อผิดพลาด `Unresolved reference` ขณะ Gradle กำลัง Compile |
| **เราตัดสินใจ / แก้อย่างไร** | ตรวจสอบโครงสร้างของ Version Catalog และแก้ไขเป็น `ktorLibs.serialization.kotlinx.json` พร้อมทั้งระบุ Dependency `"io.ktor:ktor-server-status-pages"` โดยตรง |
| **สิ่งที่ได้เรียนรู้** | Version Catalog ของแต่ละไลบรารีมีโครงสร้าง Namespace เฉพาะ การตรวจสอบ Build Error อย่างละเอียดและการอ้างอิง Dependency ให้ตรงตาม Catalog มีความสำคัญมาก |

---

### รายการที่ 2

| หัวข้อ | รายละเอียด |
|---|---|
| **Prompt ที่ใช้ (สรุป)** | พัฒนาระบบ In-Memory Repository สำหรับ Issue Tracker ที่รองรับ CRUD, การเปลี่ยนสถานะ และการกรองข้อมูล |
| **AI ตอบผิด / น่าสงสัยตรงไหน** | การใช้ `HashMap` หรือ `MutableMap` ทั่วไปอาจทำให้เกิดปัญหา Race Condition และข้อมูลสูญหายเมื่อมี Concurrent Requests เข้ามาทำงานพร้อมกัน |
| **เราตัดสินใจ / แก้อย่างไร** | เลือกใช้ `ConcurrentHashMap<Int, Issue>` ร่วมกับ `AtomicInteger` สำหรับสร้าง ID แบบ Auto-increment และใช้ฟังก์ชัน `.computeIfPresent()` เพื่อให้การอัปเดตข้อมูลและเปลี่ยนสถานะเป็นแบบ Atomic และ Thread-safe |
| **สิ่งที่ได้เรียนรู้** | การออกแบบ Backend ที่จัดเก็บข้อมูลในหน่วยความจำ (In-Memory) ต้องคำนึงถึง Concurrency และ Thread-Safety เพื่อป้องกันปัญหาข้อมูลทับซ้อนในการใช้งานจริง |

---

### รายการที่ 3

| หัวข้อ | รายละเอียด |
|---|---|
| **Prompt ที่ใช้ (สรุป)** | ปรับปรุง Standardized Error Envelope ให้ส่งข้อความแจ้งเตือนที่ชัดเจนและระบุสาเหตุของปัญหา |
| **AI ตอบผิด / น่าสงสัยตรงไหน** | ในตอนแรกส่งกลับข้อความ Error แบบทั่วไป เช่น `"Invalid request body"` หรือ `"Invalid issue id: 'abc'"` ซึ่งไม่ได้บอกว่าผิดที่ฟิลด์ใด หรือตัวเลือกที่ถูกต้องมีอะไรบ้าง |
| **เราตัดสินใจ / แก้อย่างไร** | ปรับปรุง `StatusPages` และ `IssueRoutes` ให้สร้าง Actionable Error Message เช่น ระบุฟิลด์ที่ขาดหายไป (`Missing required field 'title'`), แจ้งเตือนค่า Enum ที่อนุญาตทั้งหมด (`Allowed values are: OPEN, IN_PROGRESS, RESOLVED, CLOSED`), และระบุว่า ID ต้องเป็นจำนวนเต็มบวก |
| **สิ่งที่ได้เรียนรู้** | การออกแบบ Error Envelope ที่ดีต้องเป็น Actionable Message ที่ระบุทั้ง "ปัญหาคืออะไร" และ "ต้องแก้ไขอย่างไร" เพื่อให้ Frontend หรือผู้ใช้ API สามารถแก้ไข Request ได้อย่างถูกต้องทันที |

---

### รายการที่ 4

| หัวข้อ | รายละเอียด |
|---|---|
| **Prompt ที่ใช้ (สรุป)** | การจัดโครงสร้าง Layer ระหว่าง Route, Service และ Repository ตามหลัก Clean Architecture |
| **AI ตอบผิด / น่าสงสัยตรงไหน** | หากใส่ Logic การตรวจสอบข้อมูล (Validation) และ Business Rules ไว้ที่ Route Handler จะทำให้โค้ดซ้ำซ้อนและยากต่อการทำ Unit Test |
| **เราตัดสินใจ / แก้อย่างไร** | แยก Layer ให้ชัดเจน: Routes ทำหน้าที่รับ Request และส่งต่อ -> Service จัดการ Business Rules, การตรวจสอบความถูกต้อง (เช่น Title ห้ามว่าง), และโยน Exception -> Repository จัดการข้อมูล -> StatusPages ดักจับ Exception แปลงเป็น JSON Error Response |
| **สิ่งที่ได้เรียนรู้** | การแยก Layer ตามหลัก Separation of Concerns ช่วยให้โค้ดอ่านง่าย ดูแลง่าย และสามารถเขียน Unit Test ทดสอบเฉพาะส่วนของ Business Logic ได้อย่างมีประสิทธิภาพ |

---

### รายการที่ 5

| หัวข้อ | รายละเอียด |
|---|---|
| **Prompt ที่ใช้ (สรุป)** | สร้าง Automated Tests สำหรับส่วนของ Business Logic, Repository และ API Routes ครอบคลุมทั้ง Positive และ Negative Cases |
| **AI ตอบผิด / น่าสงสัยตรงไหน** | การเขียนทดสอบเฉพาะกรณีที่ข้อมูลถูกต้อง (Happy Path) จะไม่สามารถตรวจจับข้อผิดพลาดเมื่อผู้ใช้ส่งข้อมูลผิดรูปแบบ เช่น ส่ง Title เป็น Whitespace หรือส่ง ID ที่ไม่มีอยู่จริง |
| **เราตัดสินใจ / แก้อย่างไร** | สร้างชุดทดสอบรวม 57 การทดสอบ แบ่งเป็น Repository Tests (13 ข้อ), Service Business Logic Tests (19 ข้อ) และ Ktor `testApplication` Integration Tests (25 ข้อ) ครอบคลุมทั้ง Positive Cases (200, 201, 204), Negative Cases (400 Bad Request, 404 Not Found), Enum Validation, Status Transition, Priority Patching, Duplication, Statistics Aggregation, และ Bulk Deletion พร้อมทั้งตั้งค่า Gradle Test Logging ให้แสดงชื่อ Test Case ทุกตัวระหว่างรัน |
| **สิ่งที่ได้เรียนรู้** | การมี Automated Test Suite ที่ครอบคลุมทั้ง Unit Test และ Integration Test (ทั้ง Positive และ Negative Paths) พร้อมรายงานผลแบบ Verbose ช่วยยืนยันว่าฟังก์ชันการทำงานตรงตามข้อกำหนด 100% และช่วยให้ตรวจสอบและแก้ไข Error ได้ทันที |
