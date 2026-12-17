package net.ent.etnc.smartshop.models.ia;

import net.ent.etnc.smartshop.models.entities.*;
import net.ent.etnc.smartshop.models.entities.references.TypeMemoire;
import net.ent.etnc.smartshop.models.entities.references.TypePiece;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Recherche d'une pièce écrite par le client, sans base ni Ollama. Noms repris de InitData.
 */
class RapprochementPiecesTest {

    private static final Socket AM5 = socket("AM5");
    private static final Socket LGA1700 = socket("LGA1700");

    private static final List<Piece> CATALOGUE = List.of(
            piece(new Processeur(), "AMD Ryzen 5 7600", "AMD"),
            piece(new Processeur(), "AMD Ryzen 7 7800X3D", "AMD"),
            piece(new Processeur(), "Intel Core i5-14400F", "Intel"),
            carteMere("Gigabyte B650 GAMING X AX", "Gigabyte", "B650", AM5),
            carteMere("ASUS ROG STRIX B650-I GAMING WIFI", "ASUS", "B650", AM5),
            carteMere("MSI PRO B760M-A WIFI DDR4", "MSI", "B760", LGA1700),
            piece(new Memoire(), "Corsair Vengeance LPX 16 Go (2 x 8 Go) DDR4 3200", "Corsair"),
            piece(new Memoire(), "Corsair Vengeance 16 Go (2 x 8 Go) DDR5 5600", "Corsair"),
            piece(new Memoire(), "Kingston FURY Beast 32 Go (2 x 16 Go) DDR5 6000", "Kingston"),
            piece(new CarteGraphique(), "Gigabyte GeForce RTX 5070 WINDFORCE OC 12 Go", "Gigabyte"),
            piece(new CarteGraphique(), "Sapphire PULSE Radeon RX 9070 XT 16 Go", "Sapphire"),
            piece(new Alimentation(), "be quiet! System Power 10 450 W", "be quiet!"),
            piece(new Alimentation(), "Corsair RM650e", "Corsair"),
            piece(new Alimentation(), "Corsair RM750e", "Corsair"),
            piece(new Alimentation(), "Seasonic FOCUS GX-850", "Seasonic"),
            piece(new Boitier(), "Fractal Design North", "Fractal Design"),
            piece(new Boitier(), "NZXT H5 Flow (2024)", "NZXT"));

    @ParameterizedTest
    @CsvSource({
            "PROCESSEUR, ryzen 7 7800x3d, AMD Ryzen 7 7800X3D",
            "PROCESSEUR, i5 14400F, Intel Core i5-14400F",
            "CARTE_MERE, MSI PRO B760M-A, MSI PRO B760M-A WIFI DDR4",
            "CARTE_MERE, Gigabyte B650 Gaming X AX, Gigabyte B650 GAMING X AX",
            "ALIMENTATION, Seasonic Focus GX-850, Seasonic FOCUS GX-850",
            "BOITIER, NZXT H5 Flow, NZXT H5 Flow (2024)",
            "CARTE_GRAPHIQUE, RTX5070, Gigabyte GeForce RTX 5070 WINDFORCE OC 12 Go",
            "CARTE_GRAPHIQUE, RX 9070 XT, Sapphire PULSE Radeon RX 9070 XT 16 Go",
            "MEMOIRE, Corsair Vengeance 16 Go DDR5 5600, Corsair Vengeance 16 Go (2 x 8 Go) DDR5 5600",
            "BOITIER, Fractale Desing North, Fractal Design North",
    })
    void pieceReconnue(TypePiece type, String nom, String attendu) {
        assertThat(RapprochementPieces.trouver(type, nom, CATALOGUE)).map(Piece::getNom).contains(attendu);
    }

    @ParameterizedTest
    @CsvSource({
            // Autre modèle, malgré un nom presque identique
            "PROCESSEUR, AMD Ryzen 5 7600X",
            "PROCESSEUR, Ryzen 7 7800X",
            "PROCESSEUR, i5-14400",
            "CARTE_GRAPHIQUE, RX 9070",
            "CARTE_GRAPHIQUE, RTX 5070 Ti",
            "ALIMENTATION, Corsair RM850e",
            // Trop vague
            "PROCESSEUR, Ryzen 7",
            "MEMOIRE, 16 Go de DDR5",
            "MEMOIRE, 16Go DDR5",
            "ALIMENTATION, 450 W",
            // Marque seule, même si le catalogue n'a qu'une pièce de cette marque (revue de la PR 25)
            "ALIMENTATION, Seasonic",
            "ALIMENTATION, une alim Seasonic 850 W",
            "BOITIER, NZXT",
            "ALIMENTATION, Corsair",
            "CARTE_MERE, MSI",
            // Chipset absent du catalogue
            "CARTE_MERE, X870",
            // Plusieurs pièces possibles
            "MEMOIRE, Corsair Vengeance",
            // Bon nom, mauvais type
            "BOITIER, Ryzen 7 7800X3D",
    })
    void dansLeDouteRien(TypePiece type, String nom) {
        assertThat(RapprochementPieces.trouver(type, nom, CATALOGUE)).isEmpty();
    }

    /** Le chipset donne le socket, mais pas le type de mémoire : une B760 existe en DDR4 et en DDR5 (revue de la PR 25). */
    @ParameterizedTest
    @CsvSource({"B760, LGA1700", "carte mère B760, LGA1700", "MSI B760M, LGA1700", "B760 DDR5, LGA1700", "B650, AM5"})
    void chipsetSeulDonneSeulementLeSocket(String nom, String socket) {
        assertThat(RapprochementPieces.trouver(TypePiece.CARTE_MERE, nom, CATALOGUE)).get()
                .isInstanceOfSatisfying(CarteMere.class, c -> {
                    assertThat(c.getSocket().getLibelle()).isEqualTo(socket);
                    assertThat(c.getNom()).contains("socket " + socket + " seulement");
                    assertThat(c.getTypeMemoire()).isNull();
                    assertThat(c.getFormat()).isNull();
                    assertThat(c.getNbSlotsRam()).isNull();
                });
    }

    @Test
    void distanceDeLevenshtein() {
        assertThat(RapprochementPieces.distance("corsair", "corsair")).isZero();
        assertThat(RapprochementPieces.distance("corsaire", "corsair")).isEqualTo(1);
        assertThat(RapprochementPieces.distance("", "abc")).isEqualTo(3);
    }

    private static <P extends Piece> P piece(P piece, String nom, String nomMarque) {
        Marque marque = new Marque();
        marque.setNom(nomMarque);
        piece.setNom(nom);
        piece.setMarque(marque);
        return piece;
    }

    private static CarteMere carteMere(String nom, String marque, String chipset, Socket socket) {
        CarteMere carteMere = piece(new CarteMere(), nom, marque);
        carteMere.setChipset(chipset);
        carteMere.setSocket(socket);
        carteMere.setTypeMemoire(TypeMemoire.DDR5);
        return carteMere;
    }

    private static Socket socket(String libelle) {
        Socket socket = new Socket();
        socket.setLibelle(libelle);
        return socket;
    }
}
