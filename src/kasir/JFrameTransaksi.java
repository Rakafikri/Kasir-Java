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

/**
 *
 * @author AXIOO
 */
public class JFrameTransaksi extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(JFrameTransaksi.class.getName());
    
       private DefaultTableModel modelKeranjang;
    private int nomorTransaksi = 1;
    
    public JFrameTransaksi() {
        initComponents();
        initKeranjang();
        txtBarcode.requestFocus();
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
    
    // Hitung total belanja
    private void hitungTotal() {
        int subtotal = 0;
        
        for (int i = 0; i < modelKeranjang.getRowCount(); i++) {
            String nilai = modelKeranjang.getValueAt(i, 4).toString();
            subtotal += Integer.parseInt(nilai.replace("Rp ", "").replace(",", ""));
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
    
    // Simpan transaksi ke database
    private void simpanTransaksi() {
        if (modelKeranjang.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, 
                "Keranjang masih kosong!", "Peringatan", 
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        String uangDiterimaStr = txtUangDiterima.getText();
        if (uangDiterimaStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, 
                "Uang diterima harus diisi!", "Peringatan", 
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        int total = Integer.parseInt(lblTotal.getText().replace("Rp ", "").replace(",", ""));
        int uangDiterima = Integer.parseInt(uangDiterimaStr);
        
        if (uangDiterima < total) {
            JOptionPane.showMessageDialog(this, 
                "Uang diterima kurang!", "Peringatan", 
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        try {
            Connection conn = KoneksiDB.getKoneksi();
            conn.setAutoCommit(false); // Mulai transaksi
            
            // Generate kode transaksi
            SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss");
            String kodeTransaksi = "TRX-" + sdf.format(new Date());
            
            // Insert ke tabel transaksi
            String sqlTransaksi = "INSERT INTO transaksi (kode_transaksi, id_user, " +
                                 "subtotal, diskon, total_bayar, uang_diterima, uang_kembali) " +
                                 "VALUES (?, ?, ?, ?, ?, ?, ?)";
            PreparedStatement pstmtTransaksi = conn.prepareStatement(sqlTransaksi,Statement.RETURN_GENERATED_KEYS);
            pstmtTransaksi.setString(1, kodeTransaksi);
            pstmtTransaksi.setInt(2, 1); // id_user = 1 (admin) - bisa diubah nanti
            pstmtTransaksi.setInt(3, total);
            pstmtTransaksi.setInt(4, 0); // diskon
            pstmtTransaksi.setInt(5, total);
            pstmtTransaksi.setInt(6, uangDiterima);
            pstmtTransaksi.setInt(7, uangDiterima - total);
            pstmtTransaksi.executeUpdate();
            
            // Ambil id_transaksi yang baru insert
            ResultSet rs = pstmtTransaksi.getGeneratedKeys();
            rs.next();
            int idTransaksi = rs.getInt(1);
            rs.close();
            
            // Insert ke tabel detail_transaksi
            String sqlDetail = "INSERT INTO detail_transaksi (id_transaksi, id_barang, " +
                              "jumlah, harga_satuan, subtotal) VALUES (?, ?, ?, ?, ?)";
            PreparedStatement pstmtDetail = conn.prepareStatement(sqlDetail);
            
            for (int i = 0; i < modelKeranjang.getRowCount(); i++) {
                String namaBarang = modelKeranjang.getValueAt(i, 1).toString();
                int qty = (int) modelKeranjang.getValueAt(i, 3);
                int harga = Integer.parseInt(modelKeranjang.getValueAt(i, 2).toString()
                    .replace("Rp ", "").replace(",", ""));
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
                    JOptionPane.showMessageDialog(this, 
                        "Stok " + namaBarang + " tidak cukup!", "Error", 
                        JOptionPane.ERROR_MESSAGE);
                    conn.rollback();
                    conn.setAutoCommit(true);
                    return;
                }
                
                // Insert detail
                pstmtDetail.setInt(1, idTransaksi);
                pstmtDetail.setInt(2, idBarang);
                pstmtDetail.setInt(3, qty);
                pstmtDetail.setInt(4, harga);
                pstmtDetail.setInt(5, subtotal);
                pstmtDetail.addBatch();
                
                // Update stok barang
                String sqlUpdateStok = "UPDATE barang SET stok = ? WHERE id_barang = ?";
                PreparedStatement pstmtUpdate = conn.prepareStatement(sqlUpdateStok);
                pstmtUpdate.setInt(1, stokSekarang - qty);
                pstmtUpdate.setInt(2, idBarang);
                pstmtUpdate.executeUpdate();
                pstmtUpdate.close();
            }
            
            pstmtDetail.executeBatch();
            pstmtDetail.close();
            
            conn.commit();
            conn.setAutoCommit(true);
            
            JOptionPane.showMessageDialog(this, 
                "Transaksi berhasil!\nKode: " + kodeTransaksi, 
                "Sukses", JOptionPane.INFORMATION_MESSAGE);
            
            resetForm();
            
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, 
                "Error: " + e.getMessage(), "Error", 
                JOptionPane.ERROR_MESSAGE);
        }
    }
    
    // Tampilkan preview struk
    private void tampilkanStruk() {
        if (modelKeranjang.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, 
                "Belum ada transaksi!", "Peringatan", 
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        String struk = "════════════════════════════════\n";
        struk += "        TOKO KELONTONG POS        \n";
        struk += "════════════════════════════════\n\n";
        
        for (int i = 0; i < modelKeranjang.getRowCount(); i++) {
            String nama = modelKeranjang.getValueAt(i, 1).toString();
            int qty = (int) modelKeranjang.getValueAt(i, 3);
            String subtotal = modelKeranjang.getValueAt(i, 4).toString();
            
            struk += String.format("%-20s %3d %10s\n", nama, qty, subtotal);
        }
        
        struk += "\n────────────────────────────────\n";
        struk += "Subtotal    : " + lblSubtotal.getText() + "\n";
        struk += "Diskon      : " + lblDiskon.getText() + "\n";
        struk += "Total       : " + lblTotal.getText() + "\n";
        struk += "Uang Diterima: " + txtUangDiterima.getText() + "\n";
        struk += "Kembali     : " + lblKembali.getText() + "\n";
        struk += "\n════════════════════════════════\n";
        struk += "     Terima kasih atas kunjungan Anda!\n";
        
        JOptionPane.showMessageDialog(this, struk, 
            "Preview Struk", JOptionPane.INFORMATION_MESSAGE);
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
        btnStruk = new javax.swing.JButton();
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

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setPreferredSize(new java.awt.Dimension(950, 800));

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

        txtNamaBarang.setEditable(false);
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

        btnStruk.setText("Struk");
        btnStruk.addActionListener(this::btnStrukActionPerformed);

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
                                .addGap(59, 59, 59)
                                .addComponent(btnStruk)
                                .addGap(48, 48, 48)
                                .addComponent(btnReset)
                                .addGap(40, 40, 40)
                                .addComponent(btnKembali))
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(lblBarcode)
                                    .addComponent(lblNamaBarang))
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addGroup(layout.createSequentialGroup()
                                        .addGap(114, 114, 114)
                                        .addComponent(lblJudul))
                                    .addGroup(layout.createSequentialGroup()
                                        .addGap(59, 59, 59)
                                        .addComponent(txtBarcode, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addGap(31, 31, 31)
                                        .addComponent(btnCari))
                                    .addGroup(layout.createSequentialGroup()
                                        .addGap(59, 59, 59)
                                        .addComponent(txtNamaBarang, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))))
                            .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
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
                .addContainerGap(291, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(40, 40, 40)
                .addComponent(lblJudul)
                .addGap(37, 37, 37)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblBarcode)
                    .addComponent(txtBarcode, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnCari))
                .addGap(37, 37, 37)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(txtNamaBarang, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblNamaBarang))
                .addGap(18, 18, 18)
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
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 28, Short.MAX_VALUE)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnReset)
                    .addComponent(btnStruk)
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
        simpanTransaksi();
    }//GEN-LAST:event_btnBayarActionPerformed

    private void btnStrukActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnStrukActionPerformed
        tampilkanStruk();
    }//GEN-LAST:event_btnStrukActionPerformed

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
    private javax.swing.JButton btnStruk;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JLabel lblBarcode;
    private javax.swing.JLabel lblDiskon;
    private javax.swing.JLabel lblDiskonText;
    private javax.swing.JLabel lblJudul;
    private javax.swing.JLabel lblKembali;
    private javax.swing.JLabel lblKembaliText;
    private javax.swing.JLabel lblNamaBarang;
    private javax.swing.JLabel lblSubtotal;
    private javax.swing.JLabel lblSubtotalText;
    private javax.swing.JLabel lblTotal;
    private javax.swing.JLabel lblTotalText;
    private javax.swing.JLabel lblUangDiterimaText;
    private javax.swing.JTable tblKeranjang;
    private javax.swing.JTextField txtBarcode;
    private javax.swing.JTextField txtNamaBarang;
    private javax.swing.JTextField txtUangDiterima;
    // End of variables declaration//GEN-END:variables
}
