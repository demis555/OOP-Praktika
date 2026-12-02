package biblioteka.dao;

import biblioteka.db.Db;
import biblioteka.model.Knyga;
import biblioteka.model.Leidinys;
import biblioteka.model.Zurnalas;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/** Atsakinga už knygų ir žurnalų išsaugojimą ir nuskaitymą iš lentelės "leidinys". */
public class LeidinysDao {

    /** Išsaugo knygą arba žurnalą ir įrašo DB sugeneruotą id į objektą. */
    public void issaugoti(Leidinys l) throws SQLException {
        String sql = "INSERT INTO leidinys "
                + "(tipas, pavadinimas, metai, egzemplioriai, autorius, isbn, zanras, numeris) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = Db.connect();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            // laukai, bendri abiem tipams
            ps.setString(1, l.getTipas());
            ps.setString(2, l.getPavadinimas());
            ps.setInt(3, l.getMetai());
            ps.setInt(4, l.getEgzemplioriai());

            // laukai, būdingi tik vienam tipui; kitam tipui įrašome NULL
            if (l instanceof Knyga k) {
                ps.setString(5, k.getAutorius());
                ps.setString(6, k.getIsbn());
                ps.setString(7, k.getZanras());
                ps.setNull(8, Types.INTEGER);
            } else if (l instanceof Zurnalas z) {
                ps.setNull(5, Types.VARCHAR);
                ps.setNull(6, Types.VARCHAR);
                ps.setNull(7, Types.VARCHAR);
                ps.setInt(8, z.getNumeris());
            }
            ps.executeUpdate();

            try (ResultSet raktai = ps.getGeneratedKeys()) {
                if (raktai.next()) {
                    l.setId(raktai.getInt(1));
                }
            }
        }
    }

    /** Ieško leidinių pagal pavadinimą arba autorių. Tuščias tekstas grąžina visus. */
    public List<Leidinys> ieskoti(String tekstas) throws SQLException {
        String sql = "SELECT * FROM leidinys "
                + "WHERE pavadinimas LIKE ? OR autorius LIKE ? "
                + "ORDER BY pavadinimas";
        String sablonas = "%" + (tekstas == null ? "" : tekstas.trim()) + "%";
        List<Leidinys> sarasas = new ArrayList<>();
        try (Connection c = Db.connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, sablonas);
            ps.setString(2, sablonas);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    sarasas.add(isEilutes(rs));
                }
            }
        }
        return sarasas;
    }

    /** Įrašo į DB dabartinį leidinio egzempliorių skaičių. */
    public void atnaujintiEgzemplioriai(Leidinys l) throws SQLException {
        String sql = "UPDATE leidinys SET egzemplioriai = ? WHERE id = ?";
        try (Connection c = Db.connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, l.getEgzemplioriai());
            ps.setInt(2, l.getId());
            ps.executeUpdate();
        }
    }

    public List<Leidinys> visi() throws SQLException {
        String sql = "SELECT * FROM leidinys ORDER BY pavadinimas";
        List<Leidinys> sarasas = new ArrayList<>();
        try (Connection c = Db.connect();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                sarasas.add(isEilutes(rs));
            }
        }
        return sarasas;
    }

    public Leidinys rastiPagalId(int id) throws SQLException {
        String sql = "SELECT * FROM leidinys WHERE id = ?";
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

    /** Atnaujina esamo leidinio duomenis (tipas nekeičiamas). */
    public void atnaujinti(Leidinys l) throws SQLException {
        String sql = "UPDATE leidinys "
                + "SET pavadinimas = ?, metai = ?, egzemplioriai = ?, autorius = ?, isbn = ?, zanras = ?, numeris = ? "
                + "WHERE id = ?";
        try (Connection c = Db.connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, l.getPavadinimas());
            ps.setInt(2, l.getMetai());
            ps.setInt(3, l.getEgzemplioriai());
            if (l instanceof Knyga k) {
                ps.setString(4, k.getAutorius());
                ps.setString(5, k.getIsbn());
                ps.setString(6, k.getZanras());
                ps.setNull(7, Types.INTEGER);
            } else if (l instanceof Zurnalas z) {
                ps.setNull(4, Types.VARCHAR);
                ps.setNull(5, Types.VARCHAR);
                ps.setNull(6, Types.VARCHAR);
                ps.setInt(7, z.getNumeris());
            }
            ps.setInt(8, l.getId());
            ps.executeUpdate();
        }
    }

    public void salinti(int id) throws SQLException {
        String sql = "DELETE FROM leidinys WHERE id = ?";
        try (Connection c = Db.connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    /** Randa knygą pagal ISBN (be brūkšnelių) arba grąžina null. */
    public Leidinys rastiPagalIsbn(String isbn) throws SQLException {
        String sql = "SELECT * FROM leidinys WHERE isbn = ?";
        try (Connection c = Db.connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, isbn);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return isEilutes(rs);
                }
                return null;
            }
        }
    }

    /** Pagal stulpelį "tipas" nusprendžia, ar sukurti Knyga, ar Zurnalas. */
    private Leidinys isEilutes(ResultSet rs) throws SQLException {
        String tipas = rs.getString("tipas");
        int id = rs.getInt("id");
        String pavadinimas = rs.getString("pavadinimas");
        int metai = rs.getInt("metai");
        int egzemplioriai = rs.getInt("egzemplioriai");

        if (tipas.equals("KNYGA")) {
            return new Knyga(id, pavadinimas, metai, egzemplioriai,
                    rs.getString("autorius"), rs.getString("isbn"), rs.getString("zanras"));
        }
        return new Zurnalas(id, pavadinimas, metai, egzemplioriai, rs.getInt("numeris"));
    }
}