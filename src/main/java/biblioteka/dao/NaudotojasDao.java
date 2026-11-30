package biblioteka.dao;

import biblioteka.db.Db;
import biblioteka.model.Naudotojas;
import biblioteka.model.Role;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Atsakinga už naudotojų išsaugojimą ir nuskaitymą iš lentelės "naudotojas". */
public class NaudotojasDao {

    /** Išsaugo naują naudotoją ir įrašo DB sugeneruotą id į objektą. */
    public void issaugoti(Naudotojas n) throws SQLException {
        String sql = "INSERT INTO naudotojas "
                + "(vardas, pavarde, el_pastas, prisijungimo_vardas, slaptazodzio_hash, druska, role) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = Db.connect();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, n.getVardas());
            ps.setString(2, n.getPavarde());
            ps.setString(3, n.getElPastas());
            ps.setString(4, n.getPrisijungimoVardas());
            ps.setString(5, n.getSlaptazodzioHash());
            ps.setString(6, n.getDruska());
            ps.setString(7, n.getRole().name());
            ps.executeUpdate();

            try (ResultSet raktai = ps.getGeneratedKeys()) {
                if (raktai.next()) {
                    n.setId(raktai.getInt(1));
                }
            }
        }
    }

    /** Randa naudotoją pagal prisijungimo vardą arba grąžina null, jei tokio nėra. */
    public Naudotojas rastiPagalPrisijungimoVarda(String prisijungimoVardas) throws SQLException {
        String sql = "SELECT * FROM naudotojas WHERE prisijungimo_vardas = ?";
        try (Connection c = Db.connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, prisijungimoVardas);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return isEilutes(rs);
                }
                return null;
            }
        }
    }

    public Naudotojas rastiPagalId(int id) throws SQLException {
        String sql = "SELECT * FROM naudotojas WHERE id = ?";
        try (Connection c = Db.connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return isEilutes(rs);
                }
                return null;
            }
        }
    }

    /** Grąžina visus naudotojus pagal pavardę. */
    public List<Naudotojas> visi() throws SQLException {
        String sql = "SELECT * FROM naudotojas ORDER BY pavarde, vardas";
        List<Naudotojas> sarasas = new ArrayList<>();
        try (Connection c = Db.connect();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                sarasas.add(isEilutes(rs));
            }
        }
        return sarasas;
    }

    /** Vienos DB eilutės pavertimas Naudotojas objektu. */
    private Naudotojas isEilutes(ResultSet rs) throws SQLException {
        return new Naudotojas(
                rs.getInt("id"),
                rs.getString("vardas"),
                rs.getString("pavarde"),
                rs.getString("el_pastas"),
                rs.getString("prisijungimo_vardas"),
                rs.getString("slaptazodzio_hash"),
                rs.getString("druska"),
                Role.valueOf(rs.getString("role")));
    }
}