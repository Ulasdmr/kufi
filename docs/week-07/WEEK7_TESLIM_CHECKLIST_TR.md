# Kufi — Week 7 teslim kontrol listesi (30 Kasım 2026)

- [x] Week 6 sonrası JPA düzeltmesi ve JUnit test temeli hazır.
- [x] Spring Boot, JWT, salon, hizmet ve rezervasyon modülleri PostgreSQL üzerinde entegre edildi.
- [x] Docker PostgreSQL 16.16 sağlıklı; host 5433 / container 5432.
- [x] `.env` Git dışında; `.env.example` ve kurulum kılavuzu 5433 için güncellendi.
- [x] Canlı PostgreSQL REST entegrasyon testi **14/14 PASS**; log kaydedildi.
- [x] Eşzamanlı rezervasyon testi: **HTTP 201/409**, **1 aktif rezervasyon**, PASS; log kaydedildi.
- [x] `week7-integration` branch'i GitHub'a push edildi: commit `73e9360`.
- [x] Aynı Mac üzerinde GitHub'dan temiz clone, doğru SHA ve temiz Git durumu doğrulandı.
- [x] Temiz clone üzerinde `mvn clean verify`: **13/13 JUnit**, **BUILD SUCCESS**; kanıt özeti kaydedildi.
- [x] `REPRODUCIBILITY_RESULTS.csv` içinde R01–R07 gerçek sonuçlarla dolduruldu (yerel testler PASS_LOCAL).
- [x] Week 7 Word/PDF raporu ve Development Stage 5 kayıtları gözlenen sonuçlarla güncellendi.
- [ ] Güncellenen rapor ve temiz clone kanıtı için son GitHub commit/push yapıldı ve uzak depoda kontrol edildi.
- [ ] Bağımsız bir geliştirici veya tamamen temiz başka makinede uçtan uca Docker API kurulumu doğrulandı (henüz yapılmadı; sınırlama belgeli).
- [ ] GitHub Actions workflow başarı durumu kontrol edilerek kanıt eklendi (henüz doğrulanmadı).

**Kanıtlar:** `evidence/week-07/integration-smoke.log`, `evidence/week-07/postgres-concurrency.log`, `evidence/week-07/clean-clone-junit-summary.txt`.
