package biblioteka.dao;

import biblioteka.db.Db;
import biblioteka.model.Leidinys;
import biblioteka.model.Naudotojas;
import biblioteka.model.Paskola;
import biblioteka.model.PaskolosBusena;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Atsakinga už paskolų ir rezervacijų išsaugojimą bei nuskaitymą iš lentelės "paskola". */
public class PaskolaDao {

    // Paskolos eilutėje saugomi tik leidinio ir naudotojo id, todėl objektams surasti reikia kitų DAO
    private final NaudotojasDao naudotojasDao = new NaudotojasDao();
    private final LeidinysDao leidinysDao = new LeidinysDao();

    /** Išsaugo naują paskolą arba rezervaciją ir įrašo DB sugeneruotą id į objektą. */
    public void issaugoti(Paskola p) throws SQLException {
        String sql = "INSERT INTO paskola "
                + "(leidinio_id, naudotojo_id, busena, paemimo_data, terminas, grazinimo_data) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = Db.connect();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, p.getLeidinys().getId());
            ps.setInt(2, p.getNaudotojas().getId());
            ps.setString(3, p.getBusena().name());
            ps.setString(4, tekstas(p.getPaemimoData()));
            ps.setString(5, tekstas(p.getTerminas()));
            ps.setString(6, tekstas(p.getGrazinimoData()));
            ps.executeUpdate();

            try (ResultSet raktai = ps.getGeneratedKeys()) {
                if (raktai.next()) {
                    p.setId(raktai.getInt(1));
                }
            }
        }
    }

    /** Atnaujina esamos paskolos būseną ir datas (po patvirtinimo, atšaukimo ar grąžinimo). */
    public void atnaujinti(Paskola p) throws SQLException {
        String sql = "UPDATE paskola "
                + "SET busena = ?, paemimo_data = ?, terminas = ?, grazinimo_data = ? "
                + "WHERE id = ?";
        try (Connection c = Db.connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, p.getBusena().name());
            ps.setString(2, tekstas(p.getPaemimoData()));
            ps.setString(3, tekstas(p.getTerminas()));
            ps.setString(4, tekstas(p.getGrazinimoData()));
            ps.setInt(5, p.getId());
            ps.executeUpdate();
        }
    }

    public Paskola rastiPagalId(int id) throws SQLException {
        String sql = "SELECT * FROM paskola WHERE id = ?";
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

    /** Visos to naudotojo paskolos ir rezervacijos, naujausios pirmos. */
    public List<Paskola> rastiPagalNaudotoja(int naudotojoId) throws SQLException {
        String sql = "SELECT * FROM paskola WHERE naudotojo_id = ? ORDER BY id DESC";
        List<Paskola> sarasas = new ArrayList<>();
        try (Connection c = Db.connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, naudotojoId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    sarasas.add(isEilutes(rs));
                }
            }
        }
        return sarasas;
    }

    /** Paskolos, kurios dar nebaigtos: rezervuotos arba išduotos (negrąžintos). */
    public List<Paskola> rastiAktyvias() throws SQLException {
        String sql = "SELECT * FROM paskola WHERE busena IN ('REZERVUOTA', 'PASKOLINTA') ORDER BY id";
        List<Paskola> sarasas = new ArrayList<>();
        try (Connection c = Db.connect();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                sarasas.add(isEilutes(rs));
            }
        }
        return sarasas;
    }

    /** Paskolos, kurios išduotos ir kurių terminas jau praėjo. */
    public List<Paskola> rastiVeluojancias() throws SQLException {
        String sql = "SELECT * FROM paskola WHERE busena = 'PASKOLINTA' AND terminas < ? ORDER BY terminas";
        List<Paskola> sarasas = new ArrayList<>();
        try (Connection c = Db.connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, LocalDate.now().toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    sarasas.add(isEilutes(rs));
                }
            }
        }
        return sarasas;
    }

    /** Ar leidinys turi bent vieną paskolą ar rezervaciją (įskaitant seną istoriją). */
    public boolean turiPaskolu(int leidinioId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM paskola WHERE leidinio_id = ?";
        try (Connection c = Db.connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, leidinioId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    /** Eilutės pavertimas Paskola objektu: reikia surasti ir leidinį, ir naudotoją. */
    private Paskola isEilutes(ResultSet rs) throws SQLException {
        Naudotojas naudotojas = naudotojasDao.rastiPagalId(rs.getInt("naudotojo_id"));
        Leidinys leidinys = leidinysDao.rastiPagalId(rs.getInt("leidinio_id"));
        return new Paskola(
                rs.getInt("id"),
                leidinys,
                naudotojas,
                PaskolosBusena.valueOf(rs.getString("busena")),
                data(rs.getString("paemimo_data")),
                data(rs.getString("terminas")),
                data(rs.getString("grazinimo_data")));
    }

    /** LocalDate -> tekstas DB (null lieka null). */
    private static String tekstas(LocalDate data) {
        return data == null ? null : data.toString();
    }

    /** Tekstas iš DB -> LocalDate (null lieka null). */
    private static LocalDate data(String tekstas) {
        return tekstas == null ? null : LocalDate.parse(tekstas);
    }
}