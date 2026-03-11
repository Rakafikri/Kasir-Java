/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package config;

import java.sql.Connection;
import java.sql.DriverManager;
import javax.swing.JOptionPane;

/**
 * @author AXIOO
 */
public class KoneksiDB {
    
    private static Connection koneksi;
    
    public static Connection getKoneksi() {
        try {
            String url = "jdbc:mysql://localhost:3306/db_kasir_toko";
            String user = "root";
            String pass = "";
            
            Class.forName("com.mysql.cj.jdbc.Driver");
            koneksi = DriverManager.getConnection(url, user, pass);
            
            return koneksi;
            
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, 
                "Koneksi Gagal: " + e.getMessage());
            return null;
        }
    }
}