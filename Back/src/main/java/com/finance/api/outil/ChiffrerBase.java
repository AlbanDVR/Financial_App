package com.finance.api.outil;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Outil à lancer UNE SEULE FOIS pour chiffrer une base SQLite existante restée en clair.
 * Argument : chemin de la base. La clé est lue dans la variable d'environnement DB_KEY.
 * Une copie de sauvegarde (en clair) est faite à côté : la supprimer une fois l'appli vérifiée.
 */
public class ChiffrerBase {

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            System.err.println("Usage : ChiffrerBase <chemin de la base .db>  (clé dans DB_KEY)");
            return;
        }
        Path base = Path.of(args[0]);
        String cle = System.getenv("DB_KEY");
        if (cle == null || cle.isBlank()) {
            System.err.println("Variable d'environnement DB_KEY absente");
            return;
        }
        if (!Files.exists(base)) {
            System.err.println("Base introuvable : " + base.toAbsolutePath());
            return;
        }
        if (!estEnClair(base)) {
            System.out.println("La base n'est pas en clair (déjà chiffrée ?) : rien à faire");
            return;
        }

        Path sauvegarde = base.resolveSibling(base.getFileName() + ".avant-chiffrement.bak");
        Files.copy(base, sauvegarde, StandardCopyOption.REPLACE_EXISTING);
        System.out.println("Sauvegarde en clair : " + sauvegarde.toAbsolutePath());

        try (Connection c = DriverManager.getConnection("jdbc:sqlite:file:" + base + "?cipher=sqlcipher&legacy=4");
             Statement s = c.createStatement()) {
            s.execute("PRAGMA rekey='" + cle.replace("'", "''") + "'");
        }

        verifier(base, cle);
        System.out.println("Base chiffrée avec succès : " + base.toAbsolutePath());
    }

    private static boolean estEnClair(Path base) throws IOException {
        try (InputStream in = Files.newInputStream(base)) {
            byte[] entete = in.readNBytes(15);
            return new String(entete, StandardCharsets.US_ASCII).equals("SQLite format 3");
        }
    }

    private static void verifier(Path base, String cle) throws SQLException, IOException {
        if (estEnClair(base)) {
            throw new IllegalStateException("La base est toujours en clair après chiffrement");
        }
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:file:" + base + "?cipher=sqlcipher&legacy=4&key=" + cle);
             ResultSet r = c.createStatement().executeQuery("SELECT count(*) FROM sqlite_master")) {
            r.next();
            System.out.println(r.getInt(1) + " table(s)/index relu(s) avec la clé");
        }
    }
}