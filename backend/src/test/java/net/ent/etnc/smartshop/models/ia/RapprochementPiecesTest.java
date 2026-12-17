package net.ent.etnc.smartshop.models.ia;

import net.ent.etnc.smartshop.models.entities.*;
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

    private static final List<Piece> CATALOGUE = List.of(
            piece(new Processeur(), "AMD Ryzen 5 7600"),
            piece(new Processeur(), "AMD Ryzen 7 7800X3D"),
            piece(new Processeur(), "Intel Core i5-14400F"),
            piece(new CarteMere(), "Gigabyte B650 GAMING X AX"),
            piece(new CarteMere(), "ASUS ROG STRIX B650-I GAMING WIFI"),
            piece(new CarteMere(), "MSI PRO B760M-A WIFI DDR4"),
            piece(new Memoire(), "Corsair Vengeance LPX 16 Go (2 x 8 Go) DDR4 3200"),
            piece(new Memoire(), "Corsair Vengeance 16 Go (2 x 8 Go) DDR5 5600"),
            piece(new Memoire(), "Kingston FURY Beast 32 Go (2 x 16 Go) DDR5 6000"),
            piece(new CarteGraphique(), "Gigabyte GeForce RTX 5070 WINDFORCE OC 12 Go"),
            piece(new CarteGraphique(), "Sapphire PULSE Radeon RX 9070 XT 16 Go"),
            piece(new Alimentation(), "be quiet! System Power 10 450 W"),
            piece(new Alimentation(), "Corsair RM650e"),
            piece(new Alimentation(), "Corsair RM750e"),
            piece(new Boitier(), "Fractal Design North"));

    @ParameterizedTest
    @CsvSource({
            "PROCESSEUR, ryzen 7 7800x3d, AMD Ryzen 7 7800X3D",
            "PROCESSEUR, i5 14400F, Intel Core i5-14400F",
            "CARTE_MERE, B760, MSI PRO B760M-A WIFI DDR4",
            "CARTE_MERE, carte mère B760, MSI PRO B760M-A WIFI DDR4",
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
            // Plusieurs pièces possibles
            "CARTE_MERE, B650",
            "ALIMENTATION, Corsair",
            // Bon nom, mauvais type
            "BOITIER, Ryzen 7 7800X3D",
    })
    void dansLeDouteRien(TypePiece type, String nom) {
        assertThat(RapprochementPieces.trouver(type, nom, CATALOGUE)).isEmpty();
    }

    @Test
    void distanceDeLevenshtein() {
        assertThat(RapprochementPieces.distance("corsair", "corsair")).isZero();
        assertThat(RapprochementPieces.distance("corsaire", "corsair")).isEqualTo(1);
        assertThat(RapprochementPieces.distance("", "abc")).isEqualTo(3);
    }

    private static Piece piece(Piece piece, String nom) {
        piece.setNom(nom);
        return piece;
    }
}
