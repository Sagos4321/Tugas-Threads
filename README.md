# ServiceLogApp — Latihan Thread & Database (JDBC) Java

Aplikasi desktop berbasis **Java Swing** untuk mencatat log servis perangkat menggunakan arsitektur **DAO (Data Access Object)**, **JDBC MySQL**, serta pemrosesan latar belakang dengan **Java Thread** dan `SwingUtilities.invokeLater` agar antarmuka pengguna (GUI) tetap responsif.

---

## Fitur & Konsep yang Diterapkan

- **JDBC & MySQL Connector/J**: Koneksi ke database MySQL menggunakan `DriverManager`, `Connection`, `PreparedStatement`, dan `ResultSet`.
- **Manajemen Transaksi Database**: Menggunakan `setAutoCommit(false)`, `commit()`, dan `rollback()` saat menyimpan log baru (mencegah duplikasi status `OPEN` untuk perangkat yang sama).
- **Operasi CRUD**:
  - **Create**: Menambah data log servis baru.
  - **Read**: Menampilkan seluruh data log ke dalam `JTable`.
  - **Update**: Memperbarui status dan estimasi biaya servis.
  - **Delete**: Menghapus log berdasarkan baris yang dipilih.
- **Multithreading pada Swing**:
  - Event klik tombol menonaktifkan tombol aksi (`setEnabled(false)`) dan mengubah label status menjadi `"Saving…"` / `"Loading…"` / `"Deleting…"`.
  - Eksekusi query database dijalankan di *worker thread* (`new Thread(...)`).
  - Pembaruan komponen GUI dikembalikan ke *Event Dispatch Thread* (EDT) melalui `SwingUtilities.invokeLater(...)`.

---

## Struktur Proyek

```text
Threads/
├── lib/
│   └── mysql-connector-j-26.10.0.jar
├── src/
│   ├── ServiceLog.java
│   ├── ServiceLogDAO.java
│   └── ServiceLogFrame.java
└── README.md
