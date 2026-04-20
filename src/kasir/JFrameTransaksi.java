/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package kasir;
import config.KoneksiDB;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.Date;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;
import javax.swing.event.DocumentListener;
import com.github.sarxos.webcam.Webcam;
import com.github.sarxos.webcam.WebcamPanel;
import com.github.sarxos.webcam.WebcamResolution;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.Result;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import java.awt.BorderLayout;
import java.awt.Dimension;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 *
 * @author AXIOO
 */
    public class JFrameTransaksi extends javax.swing.JFrame {

        private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(JFrameTransaksi.class.getName());
        private DefaultTableModel modelKeranjang;
        private String currentSuggestion = "";
        private int nomorTransaksi = 1;
        private Webcam activeWebcam = null;
        private boolean isScanning = false;
        private int currentUserId = 1;

        public JFrameTransaksi(int userId) {
        initComponents();
        initKeranjang();
        txtBarcode.requestFocus();
        this.currentUserId = userId;
        
        // Autocomplete listener
        txtNamaBarang.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                cariSaranNamaBarang(txtNamaBarang.getText());
            }
            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                cariSaranNamaBarang(txtNamaBarang.getText());
            }
            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                cariSaranNamaBarang(txtNamaBarang.getText());
            }
        });

        // KeyListener untuk txtNamaBarang
        txtNamaBarang.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyPressed(java.awt.event.KeyEvent evt) {
                // Enter key pertama untuk auto-fill dari saran
                if (evt.getKeyCode() == java.awt.event.KeyEvent.VK_ENTER) {
                    if (!currentSuggestion.isEmpty() && !txtNamaBarang.getText().equals(currentSuggestion)) {
                        txtNamaBarang.setText(currentSuggestion);
                        evt.consume(); // Jangan proses enter biasa
                    } else {
                        // Enter kedua untuk cari dan tambah ke keranjang
                        if (!txtNamaBarang.getText().isEmpty()) {
                            cariBarangByNama(txtNamaBarang.getText());
                        }
                    }
                }
            }
        });
        loadKameraList();
    }
    public JFrameTransaksi() {
        this(1);
    }
    
    // Inisialisasi tabel keranjang
    private void initKeranjang() {
        modelKeranjang = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 3; // Hanya kolom Qty yang bisa diedit
            }
        };
        modelKeranjang.addColumn("No");
        modelKeranjang.addColumn("Nama Barang");
        modelKeranjang.addColumn("Harga");
        modelKeranjang.addColumn("Qty");
        modelKeranjang.addColumn("Subtotal");
        
        tblKeranjang.setModel(modelKeranjang);
    }
    
    // Cari barang by barcode
    private void cariBarang() {
        String barcode = txtBarcode.getText();
        
        if (barcode.isEmpty()) {
            JOptionPane.showMessageDialog(this, 
                "Barcode harus diisi!", "Peringatan", 
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        try {
            Connection conn = KoneksiDB.getKoneksi();
            String sql = "SELECT b.*, k.nama_kategori FROM barang b " +
                        "LEFT JOIN kategori k ON b.id_kategori = k.id_kategori " +
                        "WHERE b.barcode = ?";
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, barcode);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                txtNamaBarang.setText(rs.getString("nama_barang"));
                
                // Cek apakah barang sudah ada di keranjang
                boolean sudahAda = false;
                for (int i = 0; i < modelKeranjang.getRowCount(); i++) {
                    if (modelKeranjang.getValueAt(i, 1).equals(rs.getString("nama_barang"))) {
                        // Tambah qty
                        int qty = (int) modelKeranjang.getValueAt(i, 3);
                        qty++;
                        modelKeranjang.setValueAt(qty, i, 3);
                        
                        // Update subtotal
                        int harga = Integer.parseInt(modelKeranjang.getValueAt(i, 2).toString()
                            .replace("Rp ", "").replace(",", ""));
                        int subtotal = harga * qty;
                        modelKeranjang.setValueAt("Rp " + String.format("%,d", subtotal), i, 4);
                        
                        sudahAda = true;
                        break;
                    }
                }
                
                if (!sudahAda) {
                    // Tambah barang baru ke keranjang
                    Object[] row = {
                        modelKeranjang.getRowCount() + 1,
                        rs.getString("nama_barang"),
                        "Rp " + String.format("%,d", rs.getInt("harga_jual")),
                        1,
                        "Rp " + String.format("%,d", rs.getInt("harga_jual"))
                    };
                    modelKeranjang.addRow(row);
                }
                
                hitungTotal();
                txtBarcode.setText("");
                txtNamaBarang.setText("");
                txtBarcode.requestFocus();
                
            } else {
                JOptionPane.showMessageDialog(this, 
                    "Barang tidak ditemukan!", "Error", 
                    JOptionPane.ERROR_MESSAGE);
                txtBarcode.setText("");
                txtBarcode.requestFocus();
            }
            
            rs.close();
            pstmt.close();
            conn.close();
            
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, 
                "Error: " + e.getMessage(), "Error", 
                JOptionPane.ERROR_MESSAGE);
        }
    }
    // Cari barang by nama (dipanggil saat Enter di txtNamaBarang)
    private void cariBarangByNama(String nama) {
        try {
            Connection conn = KoneksiDB.getKoneksi();
            String sql = "SELECT b.*, k.nama_kategori FROM barang b " +
                        "LEFT JOIN kategori k ON b.id_kategori = k.id_kategori " +
                        "WHERE b.nama_barang LIKE ?";
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, "%" + nama + "%");
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                // Barang ditemukan, tambah ke keranjang
                txtBarcode.setText(rs.getString("barcode"));

                boolean sudahAda = false;
                for (int i = 0; i < modelKeranjang.getRowCount(); i++) {
                    if (modelKeranjang.getValueAt(i, 1).equals(rs.getString("nama_barang"))) {
                        int qty = (int) modelKeranjang.getValueAt(i, 3);
                        qty++;
                        modelKeranjang.setValueAt(qty, i, 3);

                        int harga = Integer.parseInt(modelKeranjang.getValueAt(i, 2).toString()
                            .replace("Rp ", "").replace(",", ""));
                        int subtotal = harga * qty;
                        modelKeranjang.setValueAt("Rp " + String.format("%,d", subtotal), i, 4);

                        sudahAda = true;
                        break;
                    }
                }

                if (!sudahAda) {
                    Object[] row = {
                        modelKeranjang.getRowCount() + 1,
                        rs.getString("nama_barang"),
                        "Rp " + String.format("%,d", rs.getInt("harga_jual")),
                        1,
                        "Rp " + String.format("%,d", rs.getInt("harga_jual"))
                    };
                    modelKeranjang.addRow(row);
                }

                hitungTotal();
                txtBarcode.setText("");
                txtNamaBarang.setText("");
                currentSuggestion = "";
                txtBarcode.requestFocus();

            } else {
                JOptionPane.showMessageDialog(this, 
                    "Barang tidak ditemukan!", "Error", 
                    JOptionPane.ERROR_MESSAGE);
            }

            rs.close();
            pstmt.close();
            conn.close();

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, 
                "Error: " + e.getMessage(), "Error", 
                JOptionPane.ERROR_MESSAGE);
        }
    }
    
    // Hitung total belanja
    private void hitungTotal() {
        int subtotal = 0;
        
        for (int i = 0; i < modelKeranjang.getRowCount(); i++) {
            // Ambil harga (kolom 2) dan Qty (kolom 3) dengan safe parsing
            String hargaStr = modelKeranjang.getValueAt(i, 2).toString().replace("Rp ", "").replace(",", "");
            int harga = Integer.parseInt(hargaStr);
            // Pakai helper method untuk qty:
            int qty = getQtyFromTable(i);
            
            subtotal += harga * qty;
        }
        
        lblSubtotal.setText("Rp " + String.format("%,d", subtotal));
        lblTotal.setText("Rp " + String.format("%,d", subtotal));
        
        // Hitung kembalian jika uang diterima sudah diisi
        hitungKembalian();
    }
    
    // Hitung kembalian
    private void hitungKembalian() {
        try {
            int total = Integer.parseInt(lblTotal.getText().replace("Rp ", "").replace(",", ""));
            String uangDiterimaStr = txtUangDiterima.getText();
            
            if (!uangDiterimaStr.isEmpty()) {
                int uangDiterima = Integer.parseInt(uangDiterimaStr);
                int kembali = uangDiterima - total;
                
                if (kembali >= 0) {
                    lblKembali.setText("Rp " + String.format("%,d", kembali));
                    lblKembali.setForeground(new java.awt.Color(0, 153, 0)); // Hijau
                } else {
                    lblKembali.setText("Rp " + String.format("%,d", kembali));
                    lblKembali.setForeground(new java.awt.Color(255, 0, 0)); // Merah
                }
            } else {
                lblKembali.setText("Rp 0");
            }
        } catch (Exception e) {
            lblKembali.setText("Rp 0");
        }
    }
    
    // Reset form
    private void resetForm() {
        modelKeranjang.setRowCount(0);
        lblSubtotal.setText("Rp 0");
        lblDiskon.setText("Rp 0");
        lblTotal.setText("Rp 0");
        txtUangDiterima.setText("");
        lblKembali.setText("Rp 0");
        txtBarcode.setText("");
        txtNamaBarang.setText("");
        txtBarcode.requestFocus();
    }

    // Load daftar webcam ke ComboBox
    private void loadKameraList() {
        cmbKamera.removeAllItems();
        cmbKamera.addItem("-- Pilih Kamera --");

        List<Webcam> webcams = Webcam.getWebcams();
        for (Webcam wc : webcams) {
            cmbKamera.addItem(wc.getName());
        }

        // Auto-select kamera pertama jika ada
        if (webcams.size() > 0) {
            cmbKamera.setSelectedIndex(1);
        }
    }

    // Helper: Decode barcode dari BufferedImage pakai ZXing
    private Result decodeBarcode(BufferedImage image) {
        try {
            BinaryBitmap bitmap = new BinaryBitmap(
                new HybridBinarizer(new BufferedImageLuminanceSource(image))
            );
            return new MultiFormatReader().decode(bitmap);
        } catch (Exception e) {
            return null;
        }
    }

    // Start live camera preview di panel
    private void startLivePreview() {
        String selectedCamera = cmbKamera.getSelectedItem().toString();
        if (selectedCamera.equals("-- Pilih Kamera --")) {
            JOptionPane.showMessageDialog(this, "Pilih kamera dulu!", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Webcam selectedWebcam = null;
        for (Webcam wc : Webcam.getWebcams()) {
            if (wc.getName().equals(selectedCamera)) {
                selectedWebcam = wc;
                break;
            }
        }

        if (selectedWebcam == null) {
            JOptionPane.showMessageDialog(this, "Kamera tidak ditemukan!", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        try {
            // Set resolution
            selectedWebcam.setViewSize(new java.awt.Dimension(640, 480));
            selectedWebcam.open();

            // Buat panel preview
            WebcamPanel panel = new WebcamPanel(selectedWebcam, new java.awt.Dimension(150, 150), true);
            panel.setFPSDisplayed(true);
            panel.setImageSizeDisplayed(false);
            panel.setFillArea(true);
            panel.setMirrored(false);

            // Start panel!
            panel.start();

            // Clear panel terlebih dahulu
            pnlCameraPreview.removeAll();

            // Set layout dan tambahkan panel
            pnlCameraPreview.setLayout(new BorderLayout());
            pnlCameraPreview.add(panel, BorderLayout.CENTER);

            // Refresh dan repaint dengan benar
            pnlCameraPreview.revalidate();
            pnlCameraPreview.repaint();

            // Paksa update UI
            pnlCameraPreview.updateUI();

            activeWebcam = selectedWebcam;
            isScanning = true;
            startAutoScan();

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error start preview: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            if (selectedWebcam != null && selectedWebcam.isOpen()) {
                selectedWebcam.close();
            }
        }
    }
    
    // Auto-scan barcode dari live preview
    private void startAutoScan() {
        new Thread(() -> {
            String lastScannedBarcode = ""; 
            long lastScanTime = 0;
            final long COOLDOWN_MS = 2000;
            while (isScanning && activeWebcam != null && activeWebcam.isOpen()) {
                try {
                    BufferedImage image = activeWebcam.getImage();
                    if (image != null) {
                        Result result = decodeBarcode(image);
                        if (result != null) {
                            String barcode = result.getText();
                            long currentTime = System.currentTimeMillis();

                            // Cek cooldown: jangan scan barcode yang sama dalam 2 detik
                            if (barcode.equals(lastScannedBarcode) && (currentTime - lastScanTime) < COOLDOWN_MS) {
                                // Masih dalam cooldown, skip
                                Thread.sleep(500);
                                continue;
                            }

                            // Update last scanned info
                            lastScannedBarcode = barcode;
                            lastScanTime = currentTime;

                            // Update UI di Event Dispatch Thread
                            javax.swing.SwingUtilities.invokeLater(() -> {
                                txtBarcode.setText(barcode);
                                JOptionPane.showMessageDialog(this, 
                                    "Barcode terdeteksi: " + barcode, 
                                    "Sukses", JOptionPane.INFORMATION_MESSAGE);
                                // Auto-cari barang
                                cariBarang();
                            });
                            // Cooldown 2 detik sebelum scan berikutnya
                            Thread.sleep(COOLDOWN_MS);
                        }
                    }
                    Thread.sleep(100); // Scan setiap 100ms
                } catch (Exception e) {
                    // Ignore error saat scanning
                }
            }
        }).start();
    }
    
    // Stop live preview
    private void stopLivePreview() {
        isScanning = false;
        if (activeWebcam != null && activeWebcam.isOpen()) {
            activeWebcam.close();
        }
        pnlCameraPreview.removeAll();
        pnlCameraPreview.repaint();
    }

    // Helper method: ambil nilai Qty dari tabel (handle Integer atau String)
    private int getQtyFromTable(int row) {
        Object value = modelKeranjang.getValueAt(row, 3); // Kolom Qty (index 3)

        if (value instanceof Integer) {
            return (Integer) value;
        } else if (value instanceof String) {
            try {
                return Integer.parseInt((String) value);
            } catch (NumberFormatException e) {
                return 1;
            }
        }
        return 1; // Default fallback
    }
    // Method untuk autocomplete nama barang
    private void cariSaranNamaBarang(String keyword) {
        if (keyword.length() < 2) {
            lblSaran.setText("");
            currentSuggestion = "";
            return;
        }

        try {
            Connection conn = KoneksiDB.getKoneksi();
            String sql = "SELECT nama_barang, barcode FROM barang " +
                        "WHERE nama_barang LIKE ? LIMIT 1";
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, keyword + "%");  // Cari yang diawali keyword
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                String nama = rs.getString("nama_barang");
                String barcode = rs.getString("barcode");
                currentSuggestion = nama;  // Simpan untuk auto-fill

                // Tampilkan di label saran
                lblSaran.setText("→ " + nama + " (" + barcode + ") [Enter untuk pilih]");
            } else {
                currentSuggestion = "";
                lblSaran.setText("");
            }

            rs.close();
            pstmt.close();
            conn.close();

        } catch (Exception e) {
            currentSuggestion = "";
            lblSaran.setText("");
        }
    }
    // Simpan transaksi ke database (terima parameter, return boolean)
    private boolean simpanTransaksi(String kodeTransaksi, int total, int uangDiterima) {
        try {
            Connection conn = KoneksiDB.getKoneksi();
            conn.setAutoCommit(false);

            // Insert ke tabel transaksi
            String sqlTransaksi = "INSERT INTO transaksi (kode_transaksi, id_user, " +
                                 "subtotal, diskon, total_bayar, uang_diterima, uang_kembali) " +
                                 "VALUES (?, ?, ?, ?, ?, ?, ?)";
            PreparedStatement pstmtTransaksi = conn.prepareStatement(sqlTransaksi, Statement.RETURN_GENERATED_KEYS);
            pstmtTransaksi.setString(1, kodeTransaksi);
            pstmtTransaksi.setInt(2, currentUserId);
            pstmtTransaksi.setInt(3, total);
            pstmtTransaksi.setInt(4, 0);
            pstmtTransaksi.setInt(5, total);
            pstmtTransaksi.setInt(6, uangDiterima);
            pstmtTransaksi.setInt(7, uangDiterima - total);
            pstmtTransaksi.executeUpdate();

            // Ambil id_transaksi
            ResultSet rs = pstmtTransaksi.getGeneratedKeys();
            rs.next();
            int idTransaksi = rs.getInt(1);
            rs.close();

            // Insert detail_transaksi + update stok
            String sqlDetail = "INSERT INTO detail_transaksi (id_transaksi, id_barang, jumlah, harga_satuan, subtotal) VALUES (?, ?, ?, ?, ?)";
            PreparedStatement pstmtDetail = conn.prepareStatement(sqlDetail);

            for (int i = 0; i < modelKeranjang.getRowCount(); i++) {
                String namaBarang = modelKeranjang.getValueAt(i, 1).toString();
                int qty = getQtyFromTable(i);
                int harga = Integer.parseInt(modelKeranjang.getValueAt(i, 2).toString().replace("Rp ", "").replace(",", ""));
                int subtotal = qty * harga;
                
                // Ambil id_barang dari nama barang
                String sqlBarang = "SELECT id_barang, stok FROM barang WHERE nama_barang = ?";
                PreparedStatement pstmtBarang = conn.prepareStatement(sqlBarang);
                pstmtBarang.setString(1, namaBarang);
                ResultSet rsBarang = pstmtBarang.executeQuery();
                rsBarang.next();
                int idBarang = rsBarang.getInt("id_barang");
                int stokSekarang = rsBarang.getInt("stok");
                rsBarang.close();
                pstmtBarang.close();

                // Cek stok
                if (stokSekarang < qty) {
                    conn.rollback();
                    conn.setAutoCommit(true);
                    JOptionPane.showMessageDialog(this, "Stok " + namaBarang + " tidak cukup!", "Error", JOptionPane.ERROR_MESSAGE);
                    return false;
                }
                
                // Insert detail
                pstmtDetail.setInt(1, idTransaksi);
                pstmtDetail.setInt(2, idBarang);
                pstmtDetail.setInt(3, qty);
                pstmtDetail.setInt(4, harga);
                pstmtDetail.setInt(5, subtotal);
                pstmtDetail.addBatch();
                
                // Update stok barang
                String sqlUpdate = "UPDATE barang SET stok = ? WHERE id_barang = ?";
                PreparedStatement pstmtUpdate = conn.prepareStatement(sqlUpdate);
                pstmtUpdate.setInt(1, stokSekarang - qty);
                pstmtUpdate.setInt(2, idBarang);
                pstmtUpdate.executeUpdate();
                pstmtUpdate.close();
            }
            
            pstmtDetail.executeBatch();
            pstmtDetail.close();
            
            conn.commit();
            conn.setAutoCommit(true);

            resetForm();  // Reset form setelah sukses
            return true;  // Return true jika sukses

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            return false;  // Return false jika error
        }
    }

    // Tampilkan struk + konfirmasi sebelum simpan
    private boolean tampilkanKonfirmasiStruk(String kodeTransaksi, int total, int uangDiterima) {
        String struk = "════════════════════════════════\n";
        struk += "                              TOKO KELONTONG         \n";
        struk += "════════════════════════════════\n";
        struk += "Kode: " + kodeTransaksi + "\n";
        struk += "Tanggal: " + new SimpleDateFormat("dd/MM/yyyy HH:mm").format(new Date()) + "\n\n";

        for (int i = 0; i < modelKeranjang.getRowCount(); i++) {
            String nama = modelKeranjang.getValueAt(i, 1).toString();
            int qty = getQtyFromTable(i);  // Pakai helper
            String subtotal = modelKeranjang.getValueAt(i, 4).toString();
            struk += String.format("%-20s x%-3d %10s\n", nama, qty, subtotal);
        }

        struk += "\n────────────────────────────────\n";
        struk += "Total Bayar   : Rp " + String.format("%,d", total) + "\n";
        struk += "Uang Diterima : Rp " + String.format("%,d", uangDiterima) + "\n";
        struk += "Kembali       : Rp " + String.format("%,d", (uangDiterima - total)) + "\n";
        struk += "\n════════════════════════════════\n";
        struk += "     Terima kasih!\n";

        // OK = lanjut simpan, Cancel = batal
        int result = JOptionPane.showConfirmDialog(
            this, struk, "Konfirmasi Pembayaran", 
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.INFORMATION_MESSAGE
        );

        return (result == JOptionPane.OK_OPTION);
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblJudul = new javax.swing.JLabel();
        lblBarcode = new javax.swing.JLabel();
        txtBarcode = new javax.swing.JTextField();
        btnCari = new javax.swing.JButton();
        lblNamaBarang = new javax.swing.JLabel();
        txtNamaBarang = new javax.swing.JTextField();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblKeranjang = new javax.swing.JTable();
        btnBayar = new javax.swing.JButton();
        btnReset = new javax.swing.JButton();
        btnKembali = new javax.swing.JButton();
        lblSubtotalText = new javax.swing.JLabel();
        lblSubtotal = new javax.swing.JLabel();
        lblDiskonText = new javax.swing.JLabel();
        lblDiskon = new javax.swing.JLabel();
        lblTotalText = new javax.swing.JLabel();
        lblTotal = new javax.swing.JLabel();
        lblUangDiterimaText = new javax.swing.JLabel();
        txtUangDiterima = new javax.swing.JTextField();
        lblKembaliText = new javax.swing.JLabel();
        lblKembali = new javax.swing.JLabel();
        lblSaran = new javax.swing.JLabel();
        cmbKamera = new javax.swing.JComboBox<>();
        pnlCameraPreview = new javax.swing.JPanel();
        btnStartPreview = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);

        lblJudul.setText("TRANSAKSI PENJUALAN");

        lblBarcode.setText("Barcode :");

        txtBarcode.setPreferredSize(new java.awt.Dimension(100, 22));
        txtBarcode.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                txtBarcodeKeyPressed(evt);
            }
        });

        btnCari.setText("Cari");
        btnCari.addActionListener(this::btnCariActionPerformed);

        lblNamaBarang.setText("Nama Barang :");

        txtNamaBarang.setPreferredSize(new java.awt.Dimension(100, 22));

        tblKeranjang.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null}
            },
            new String [] {
                "No", "Nama Barang", "Harga", "Qty", "Subtotal"
            }
        ));
        jScrollPane1.setViewportView(tblKeranjang);

        btnBayar.setText("Bayar");
        btnBayar.addActionListener(this::btnBayarActionPerformed);

        btnReset.setText("Reset");
        btnReset.addActionListener(this::btnResetActionPerformed);

        btnKembali.setText("Kembali");
        btnKembali.addActionListener(this::btnKembaliActionPerformed);

        lblSubtotalText.setText("Subtotal :");

        lblSubtotal.setText("Rp 0");

        lblDiskonText.setText("Diskon :");

        lblDiskon.setText("Rp 0");

        lblTotalText.setText("Total Bayar :");

        lblTotal.setText("Rp 0");

        lblUangDiterimaText.setText("Uang Diterima :");

        txtUangDiterima.setPreferredSize(new java.awt.Dimension(100, 22));
        txtUangDiterima.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyPressed(java.awt.event.KeyEvent evt) {
                txtUangDiterimaKeyPressed(evt);
            }
        });

        lblKembaliText.setText("Kembali :");

        lblKembali.setText("Rp 0");

        cmbKamera.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));

        javax.swing.GroupLayout pnlCameraPreviewLayout = new javax.swing.GroupLayout(pnlCameraPreview);
        pnlCameraPreview.setLayout(pnlCameraPreviewLayout);
        pnlCameraPreviewLayout.setHorizontalGroup(
            pnlCameraPreviewLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 150, Short.MAX_VALUE)
        );
        pnlCameraPreviewLayout.setVerticalGroup(
            pnlCameraPreviewLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 150, Short.MAX_VALUE)
        );

        btnStartPreview.setText("Start Preview");
        btnStartPreview.addActionListener(this::btnStartPreviewActionPerformed);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGap(209, 209, 209)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(btnBayar)
                                .addGap(106, 106, 106)
                                .addComponent(btnReset)
                                .addGap(113, 113, 113)
                                .addComponent(btnKembali))
                            .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(lblBarcode)
                                    .addComponent(lblNamaBarang))
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(lblJudul)
                                    .addGroup(layout.createSequentialGroup()
                                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                            .addGroup(layout.createSequentialGroup()
                                                .addComponent(txtBarcode, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                                .addGap(31, 31, 31)
                                                .addComponent(btnCari))
                                            .addGroup(layout.createSequentialGroup()
                                                .addComponent(txtNamaBarang, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                                .addGap(18, 18, 18)
                                                .addComponent(lblSaran)))
                                        .addGap(18, 18, 18)
                                        .addComponent(cmbKamera, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 120, Short.MAX_VALUE)
                                .addComponent(pnlCameraPreview, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(2, 2, 2))))
                    .addGroup(layout.createSequentialGroup()
                        .addGap(224, 224, 224)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lblUangDiterimaText)
                            .addComponent(lblSubtotalText)
                            .addComponent(lblDiskonText)
                            .addComponent(lblTotalText))
                        .addGap(18, 18, 18)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lblTotal)
                            .addGroup(layout.createSequentialGroup()
                                .addGap(1, 1, 1)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(lblDiskon)
                                    .addGroup(layout.createSequentialGroup()
                                        .addComponent(lblSubtotal)
                                        .addGap(126, 126, 126)
                                        .addComponent(lblKembaliText)
                                        .addGap(18, 18, 18)
                                        .addComponent(lblKembali))))
                            .addComponent(txtUangDiterima, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))))
                .addGap(98, 98, 98))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addGap(0, 0, Short.MAX_VALUE)
                .addComponent(btnStartPreview)
                .addGap(145, 145, 145))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGap(40, 40, 40)
                        .addComponent(lblJudul)
                        .addGap(37, 37, 37)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(lblBarcode)
                            .addComponent(txtBarcode, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(btnCari)
                            .addComponent(cmbKamera, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(37, 37, 37)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(txtNamaBarang, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(lblNamaBarang)
                            .addComponent(lblSaran)))
                    .addGroup(layout.createSequentialGroup()
                        .addGap(11, 11, 11)
                        .addComponent(btnStartPreview)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(pnlCameraPreview, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 300, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblSubtotalText)
                    .addComponent(lblSubtotal)
                    .addComponent(lblKembaliText)
                    .addComponent(lblKembali))
                .addGap(18, 18, 18)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblDiskonText)
                    .addComponent(lblDiskon))
                .addGap(24, 24, 24)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblTotalText)
                    .addComponent(lblTotal))
                .addGap(18, 18, 18)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblUangDiterimaText)
                    .addComponent(txtUangDiterima, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 24, Short.MAX_VALUE)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnReset)
                    .addComponent(btnBayar)
                    .addComponent(btnKembali))
                .addGap(109, 109, 109))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnCariActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCariActionPerformed
        cariBarang();
    }//GEN-LAST:event_btnCariActionPerformed

    private void btnBayarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnBayarActionPerformed
        // Validasi keranjang
        if (modelKeranjang.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Keranjang masih kosong!", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Validasi uang
        String uangStr = txtUangDiterima.getText();
        if (uangStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Uang diterima harus diisi!", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int total = Integer.parseInt(lblTotal.getText().replace("Rp ", "").replace(",", ""));
        int uangDiterima = Integer.parseInt(uangStr);

        if (uangDiterima < total) {
            JOptionPane.showMessageDialog(this, "Uang kurang! Kekurangan: Rp " + String.format("%,d", (total - uangDiterima)), "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Generate kode transaksi
        String kodeTransaksi = "TRX-" + new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());

        // Tampilkan struk + konfirmasi
        boolean confirmed = tampilkanKonfirmasiStruk(kodeTransaksi, total, uangDiterima);

        if (confirmed) {
            // User klik OK → simpan ke DB
            boolean success = simpanTransaksi(kodeTransaksi, total, uangDiterima);

            if (success) {
                JOptionPane.showMessageDialog(this, "Transaksi berhasil!\nKode: " + kodeTransaksi, "Sukses", JOptionPane.INFORMATION_MESSAGE);
            }
        }
    }//GEN-LAST:event_btnBayarActionPerformed

    private void btnResetActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnResetActionPerformed
        int confirm = JOptionPane.showConfirmDialog(this, 
            "Reset transaksi?", "Konfirmasi", 
            JOptionPane.YES_NO_OPTION);
        
        if (confirm == JOptionPane.YES_OPTION) {
            resetForm();
        }
    }//GEN-LAST:event_btnResetActionPerformed

    private void btnKembaliActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnKembaliActionPerformed
        this.dispose();
    }//GEN-LAST:event_btnKembaliActionPerformed

    private void txtBarcodeKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_txtBarcodeKeyPressed
        if (evt.getKeyCode() == java.awt.event.KeyEvent.VK_ENTER) {
            cariBarang();
        }
    }//GEN-LAST:event_txtBarcodeKeyPressed

    private void txtUangDiterimaKeyPressed(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_txtUangDiterimaKeyPressed
       if (evt.getKeyCode() == java.awt.event.KeyEvent.VK_ENTER) {
    hitungKembalian();
        }
    }//GEN-LAST:event_txtUangDiterimaKeyPressed

    private void btnStartPreviewActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnStartPreviewActionPerformed
        if (btnStartPreview.getText().equals("Start Camera")) {
            startLivePreview();
            btnStartPreview.setText("Stop Camera");
        } else {
            stopLivePreview();
            btnStartPreview.setText("Start Camera");
        }
    }//GEN-LAST:event_btnStartPreviewActionPerformed
    private void tblKeranjangMouseClicked(java.awt.event.MouseEvent evt) {                                          
        hitungTotal();
    }          
    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> new JFrameTransaksi().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnBayar;
    private javax.swing.JButton btnCari;
    private javax.swing.JButton btnKembali;
    private javax.swing.JButton btnReset;
    private javax.swing.JButton btnStartPreview;
    private javax.swing.JComboBox<String> cmbKamera;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JLabel lblBarcode;
    private javax.swing.JLabel lblDiskon;
    private javax.swing.JLabel lblDiskonText;
    private javax.swing.JLabel lblJudul;
    private javax.swing.JLabel lblKembali;
    private javax.swing.JLabel lblKembaliText;
    private javax.swing.JLabel lblNamaBarang;
    private javax.swing.JLabel lblSaran;
    private javax.swing.JLabel lblSubtotal;
    private javax.swing.JLabel lblSubtotalText;
    private javax.swing.JLabel lblTotal;
    private javax.swing.JLabel lblTotalText;
    private javax.swing.JLabel lblUangDiterimaText;
    private javax.swing.JPanel pnlCameraPreview;
    private javax.swing.JTable tblKeranjang;
    private javax.swing.JTextField txtBarcode;
    private javax.swing.JTextField txtNamaBarang;
    private javax.swing.JTextField txtUangDiterima;
    // End of variables declaration//GEN-END:variables
}
