# CS2Crate v2.0.0 (Minecraft Paper 26.2)

ปลั๊กอินกล่องสุ่มสไตล์ CS2 รองรับระบบ **กุญแจผูกเฉพาะกล่อง** และ **โฟลเดอร์ `crates/`** สำหรับเพิ่มกล่องและกุญแจใหม่ได้ไม่จำกัด

## ชุดกล่องเริ่มต้นที่เตรียมไว้ให้
1. **Chest Gold (`gold`)** -> ใช้ **Key Gold** เท่านั้น (`plugins/CS2Crate/crates/gold.yml`)
2. **Chest Diamond (`diamond`)** -> ใช้ **Key Diamond** เท่านั้น (`plugins/CS2Crate/crates/diamond.yml`)

## วิธี Build เป็นไฟล์ `.jar`
### วิธีที่ 1: รันในเครื่อง (ต้องมี JDK 25 + Maven)
- Windows: ดับเบิลคลิกไฟล์ `build.bat`
- macOS / Linux: รัน `./build.sh` หรือ `mvn clean package`
- นำไฟล์ `target/CS2Crate-2.0.0.jar` ไปใส่ในโฟลเดอร์ `plugins/` ของเซิร์ฟเวอร์

### วิธีที่ 2: ไม่มี Maven ในเครื่อง (ใช้ GitHub Actions ฟรี)
- อัปโหลดโฟลเดอร์นี้ขึ้น GitHub Repository แล้วเปิดแท็บ **Actions** -> กดรัน **Build CS2Crate Plugin JAR** แล้วดาวน์โหลดไฟล์ `.jar` ไปใช้งานได้ทันที

## วิธีตั้งค่าใช้งานในเกม
1. วางกล่อง (Chest) 2 ใบในแมพ
2. เล็งไปที่กล่องใบแรก พิมพ์ `/crate setchest gold`
3. เล็งไปที่กล่องใบที่สอง พิมพ์ `/crate setchest diamond`
4. เสกกุญแจทดสอบ:
   - `/crate givekey <ชื่อเรา> gold 1`
   - `/crate givekey <ชื่อเรา> diamond 1`
5. ลองนำ `Key Gold` ไปคลิกขวาที่ `Chest Diamond` -> ระบบจะแจ้งเตือนและปฏิเสธทันที
6. นำ `Key Gold` คลิกขวาที่ `Chest Gold` -> หน้าต่างสุ่มหมุนแบบ CS2 จะทำงานทันที (คลิกซ้ายที่กล่องเพื่อดูรายการของและ Drop Rate)
7. ปรับแก้ของและ Drop Rate ผ่าน UI: `/crate admin`

## วิธีเพิ่ม Chest และ Key ชุดใหม่ในอนาคต
- **วิธีในเกม**: พิมพ์ `/crate create emerald` -> ระบบจะสร้างไฟล์ `plugins/CS2Crate/crates/emerald.yml` ให้ทันที แล้วเข้าไปใส่ของผ่าน `/crate admin emerald`
- **วิธีผ่านไฟล์**: ก๊อปปี้ไฟล์ `gold.yml` ในโฟลเดอร์ `plugins/CS2Crate/crates/` ตั้งชื่อใหม่ เช่น `ruby.yml` แก้ไขชื่อกล่อง/กุญแจ แล้วพิมพ์ `/crate reload`
