package net.ent.etnc.smartshop.init;

import lombok.RequiredArgsConstructor;
import net.datafaker.Faker;
import net.ent.etnc.smartshop.models.entities.*;
import net.ent.etnc.smartshop.models.entities.references.*;
import net.ent.etnc.smartshop.models.services.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Catalogue de test de Smart Shop, créé au démarrage si la table des configurations est vide.
 * <p>
 * Contenu (modèle de données v1 de JOUAN) :
 * <ul>
 *     <li>les marques et les sockets (référentiels) ;</li>
 *     <li>4 à 6 pièces réalistes par type (processeur, carte mère, mémoire, carte graphique,
 *     alimentation, boîtier, refroidissement, stockage) ;</li>
 *     <li>8 configurations, au moins une par usage, qui respectent toutes les règles R1 à R8 ;</li>
 *     <li>quelques clients et commandes validées, pour le bloc « Meilleures ventes » de l'accueil.</li>
 * </ul>
 * Les pièces et les configurations sont écrites à la main (et non tirées au hasard avec Datafaker) :
 * le chatbot doit pouvoir les conseiller, elles doivent donc être réelles et compatibles entre elles.
 * Datafaker sert seulement aux noms des clients de test.
 * <p>
 * À ADAPTER : les entités sont écrites par CRABOS à partir du modèle. Si un nom de classe, de service
 * ou de champ diffère, seules les petites méthodes de création en bas de ce fichier sont à corriger.
 */
@Component
@RequiredArgsConstructor
public class InitData implements CommandLineRunner {

    /** Générateur de données en français (noms des clients de test). */
    private final Faker faker = new Faker(Locale.FRANCE);

    /** Référentiels. */
    private final ServiceMarque serviceMarque;
    private final ServiceSocket serviceSocket;

    /** Une table par type de pièce (héritage JOINED) : un service par type. */
    private final ServiceProcesseur serviceProcesseur;
    private final ServiceCarteMere serviceCarteMere;
    private final ServiceMemoire serviceMemoire;
    private final ServiceCarteGraphique serviceCarteGraphique;
    private final ServiceAlimentation serviceAlimentation;
    private final ServiceBoitier serviceBoitier;
    private final ServiceRefroidissement serviceRefroidissement;
    private final ServiceStockage serviceStockage;

    /** Configurations, clients et commandes. */
    private final ServiceConfiguration serviceConfiguration;
    private final ServiceUtilisateur serviceUtilisateur;
    private final ServiceCommande serviceCommande;
    private final ServiceLigneCommande serviceLigneCommande;

    /** Marques déjà créées, retrouvées par leur nom. */
    private final Map<String, Marque> marques = new HashMap<>();

    /** Sockets déjà créés, retrouvés par leur libellé. */
    private final Map<String, Socket> sockets = new HashMap<>();

    @Override
    public void run(String... args) throws Exception {
        // Déjà rempli (ex. ddl-auto passé à update) : on ne recrée rien
        if (serviceConfiguration.count() > 0) {
            return;
        }
        // Ordre imposé par les clés étrangères : d'abord ce qui ne dépend de rien
        initMarques();
        initSockets();
        List<Configuration> configurations = initCatalogue();
        initCommandes(configurations);
    }

    // ---------------------------------------------------------------------------------------------
    // Référentiels
    // ---------------------------------------------------------------------------------------------

    /** Marques des pièces du catalogue. */
    private void initMarques() {
        List<String> noms = List.of("AMD", "Intel", "ASUS", "MSI", "Gigabyte", "Corsair", "Kingston", "G.Skill",
                "Sapphire", "be quiet!", "Seasonic", "Fractal Design", "NZXT", "Lian Li", "Cooler Master",
                "Arctic", "Noctua", "Crucial", "Samsung", "Western Digital");
        List<Marque> liste = new ArrayList<>();
        for (String nom : noms) {
            Marque marque = new Marque();
            marque.setNom(nom);
            liste.add(marque);
        }
        serviceMarque.saveAll(liste).forEach(m -> marques.put(m.getNom(), m));
    }

    /** Sockets des processeurs et cartes mères (AMD : AM4, AM5 ; Intel : LGA1700, LGA1851). */
    private void initSockets() {
        List<Socket> liste = new ArrayList<>();
        for (String libelle : List.of("AM4", "AM5", "LGA1700", "LGA1851")) {
            Socket socket = new Socket();
            socket.setLibelle(libelle);
            liste.add(socket);
        }
        serviceSocket.saveAll(liste).forEach(s -> sockets.put(s.getLibelle(), s));
    }

    // ---------------------------------------------------------------------------------------------
    // Pièces et configurations
    // ---------------------------------------------------------------------------------------------

    /**
     * Crée les pièces puis les 8 configurations.
     * Les vérifications R1 à R8 de chaque configuration sont détaillées dans son commentaire.
     *
     * @return les configurations créées, dans l'ordre de création
     */
    private List<Configuration> initCatalogue() {
        // --- Processeurs : nom, prix, marque, socket, DDR4, DDR5, TDP (W), graphique intégré, cœurs, GHz
        Processeur r5_5600g = processeur("AMD Ryzen 5 5600G", "129.90", "AMD", "AM4", true, false, 65, true, 6, 3.9);
        Processeur r5_7600 = processeur("AMD Ryzen 5 7600", "189.90", "AMD", "AM5", false, true, 65, true, 6, 3.8);
        Processeur r7_7800x3d = processeur("AMD Ryzen 7 7800X3D", "369.90", "AMD", "AM5", false, true, 120, true, 8, 4.2);
        Processeur r9_9950x = processeur("AMD Ryzen 9 9950X", "559.90", "AMD", "AM5", false, true, 170, true, 16, 4.3);
        Processeur i5_14400f = processeur("Intel Core i5-14400F", "169.90", "Intel", "LGA1700", true, true, 65, false, 10, 2.5);
        Processeur u7_265k = processeur("Intel Core Ultra 7 265K", "299.90", "Intel", "LGA1851", false, true, 125, true, 20, 3.9);
        serviceProcesseur.saveAll(List.of(r5_5600g, r5_7600, r7_7800x3d, r9_9950x, i5_14400f, u7_265k));

        // --- Cartes mères : nom, prix, marque, socket, mémoire, format, slots RAM, RAM max (Go), chipset
        CarteMere b550m = carteMere("MSI B550M PRO-VDH WIFI", "109.90", "MSI", "AM4", TypeMemoire.DDR4, FormatCarteMere.MATX, 4, 128, "B550");
        CarteMere b650 = carteMere("Gigabyte B650 GAMING X AX", "179.90", "Gigabyte", "AM5", TypeMemoire.DDR5, FormatCarteMere.ATX, 4, 192, "B650");
        CarteMere b650i = carteMere("ASUS ROG STRIX B650-I GAMING WIFI", "259.90", "ASUS", "AM5", TypeMemoire.DDR5, FormatCarteMere.ITX, 2, 96, "B650");
        CarteMere b760m = carteMere("MSI PRO B760M-A WIFI DDR4", "139.90", "MSI", "LGA1700", TypeMemoire.DDR4, FormatCarteMere.MATX, 4, 128, "B760");
        CarteMere z890 = carteMere("ASUS TUF GAMING Z890-PLUS WIFI", "299.90", "ASUS", "LGA1851", TypeMemoire.DDR5, FormatCarteMere.ATX, 4, 192, "Z890");
        serviceCarteMere.saveAll(List.of(b550m, b650, b650i, b760m, z890));

        // --- Mémoire (un kit) : nom, prix, marque, type, nb barrettes, capacité totale (Go), fréquence (MHz)
        Memoire ddr4_16 = memoire("Corsair Vengeance LPX 16 Go (2 x 8 Go) DDR4 3200", "39.90", "Corsair", TypeMemoire.DDR4, 2, 16, 3200);
        Memoire ddr4_32 = memoire("Kingston FURY Beast 32 Go (2 x 16 Go) DDR4 3600", "74.90", "Kingston", TypeMemoire.DDR4, 2, 32, 3600);
        Memoire ddr5_16 = memoire("Corsair Vengeance 16 Go (2 x 8 Go) DDR5 5600", "59.90", "Corsair", TypeMemoire.DDR5, 2, 16, 5600);
        Memoire ddr5_32 = memoire("Kingston FURY Beast 32 Go (2 x 16 Go) DDR5 6000", "109.90", "Kingston", TypeMemoire.DDR5, 2, 32, 6000);
        Memoire ddr5_64 = memoire("G.Skill Trident Z5 RGB 64 Go (2 x 32 Go) DDR5 6000", "219.90", "G.Skill", TypeMemoire.DDR5, 2, 64, 6000);
        serviceMemoire.saveAll(List.of(ddr4_16, ddr4_32, ddr5_16, ddr5_32, ddr5_64));

        // --- Cartes graphiques : nom, prix, marque, longueur (mm), TDP (W), alim recommandée (W), VRAM (Go)
        CarteGraphique rtx5060 = carteGraphique("MSI GeForce RTX 5060 VENTUS 2X OC 8 Go", "319.90", "MSI", 197, 145, 550, 8);
        CarteGraphique rx9060xt = carteGraphique("Sapphire PULSE Radeon RX 9060 XT 16 Go", "379.90", "Sapphire", 240, 160, 500, 16);
        CarteGraphique rtx5070 = carteGraphique("Gigabyte GeForce RTX 5070 WINDFORCE OC 12 Go", "599.90", "Gigabyte", 261, 250, 650, 12);
        CarteGraphique rx9070xt = carteGraphique("Sapphire PULSE Radeon RX 9070 XT 16 Go", "699.90", "Sapphire", 280, 304, 750, 16);
        CarteGraphique rtx5080 = carteGraphique("ASUS TUF Gaming GeForce RTX 5080 OC 16 Go", "1299.90", "ASUS", 348, 360, 850, 16);
        serviceCarteGraphique.saveAll(List.of(rtx5060, rx9060xt, rtx5070, rx9070xt, rtx5080));

        // --- Alimentations : nom, prix, marque, puissance (W), certification
        Alimentation alim450 = alimentation("be quiet! System Power 10 450 W", "54.90", "be quiet!", 450, "80 PLUS Bronze");
        Alimentation alim650 = alimentation("Corsair RM650e", "89.90", "Corsair", 650, "80 PLUS Gold");
        Alimentation alim750 = alimentation("Corsair RM750e", "104.90", "Corsair", 750, "80 PLUS Gold");
        Alimentation alim750sfx = alimentation("Corsair SF750 (format SFX)", "169.90", "Corsair", 750, "80 PLUS Platinum");
        Alimentation alim850 = alimentation("Seasonic FOCUS GX-850", "139.90", "Seasonic", 850, "80 PLUS Gold");
        Alimentation alim1000 = alimentation("be quiet! Dark Power 13 1000 W", "279.90", "be quiet!", 1000, "80 PLUS Titanium");
        serviceAlimentation.saveAll(List.of(alim450, alim650, alim750, alim750sfx, alim850, alim1000));

        // --- Boîtiers : nom, prix, marque, format max, longueur GPU max, hauteur ventirad max, radiateur max (mm)
        Boitier popMini = boitier("Fractal Design Pop Mini Air", "79.90", "Fractal Design", FormatCarteMere.MATX, 405, 170, 280);
        Boitier h5Flow = boitier("NZXT H5 Flow (2024)", "94.90", "NZXT", FormatCarteMere.ATX, 365, 165, 280);
        Boitier north = boitier("Fractal Design North", "139.90", "Fractal Design", FormatCarteMere.ATX, 355, 170, 360);
        Boitier o11Evo = boitier("Lian Li O11 Dynamic EVO", "159.90", "Lian Li", FormatCarteMere.ATX, 426, 167, 360);
        Boitier nr200p = boitier("Cooler Master MasterBox NR200P", "99.90", "Cooler Master", FormatCarteMere.ITX, 336, 155, 280);
        serviceBoitier.saveAll(List.of(popMini, h5Flow, north, o11Evo, nr200p));

        // --- Refroidissements : nom, prix, marque, type, hauteur (air) ou taille du radiateur (watercooling), sockets
        String[] tousSockets = {"AM4", "AM5", "LGA1700", "LGA1851"};
        Refroidissement freezer36 = refroidissement("Arctic Freezer 36", "29.90", "Arctic", TypeRefroidissement.AIR, 159, null, tousSockets);
        Refroidissement nhl12s = refroidissement("Noctua NH-L12S (bas profil)", "59.90", "Noctua", TypeRefroidissement.AIR, 70, null, tousSockets);
        Refroidissement nhd15 = refroidissement("Noctua NH-D15 G2", "149.90", "Noctua", TypeRefroidissement.AIR, 168, null, tousSockets);
        Refroidissement lf240 = refroidissement("Arctic Liquid Freezer III 240", "79.90", "Arctic", TypeRefroidissement.WATERCOOLING, null, 240, tousSockets);
        Refroidissement lf360 = refroidissement("Arctic Liquid Freezer III 360", "109.90", "Arctic", TypeRefroidissement.WATERCOOLING, null, 360, tousSockets);
        serviceRefroidissement.saveAll(List.of(freezer36, nhl12s, nhd15, lf240, lf360));

        // --- Stockage : nom, prix, marque, type, capacité (Go)
        Stockage p3_500 = stockage("Crucial P3 Plus 500 Go", "39.90", "Crucial", TypeStockage.NVME, 500);
        Stockage evo_1to = stockage("Samsung 990 EVO Plus 1 To", "84.90", "Samsung", TypeStockage.NVME, 1000);
        Stockage sn850x_2to = stockage("WD_BLACK SN850X 2 To", "149.90", "Western Digital", TypeStockage.NVME, 2000);
        Stockage sata_1to = stockage("Samsung 870 EVO 1 To", "89.90", "Samsung", TypeStockage.SATA, 1000);
        Stockage hdd_2to = stockage("WD Blue 2 To (7200 tr/min)", "64.90", "Western Digital", TypeStockage.HDD, 2000);
        serviceStockage.saveAll(List.of(p3_500, evo_1to, sn850x_2to, sata_1to, hdd_2to));
        // hdd_2to n'est dans aucune configuration : l'administrateur peut l'utiliser pendant la démo

        // --- Configurations
        // Rappel R7 : puissance alim >= (TDP CPU + TDP GPU + 75 W) x 1,3 ET >= alim recommandée du GPU
        LocalDate aujourdhui = LocalDate.now();
        List<Configuration> configurations = new ArrayList<>();

        // Bureautique : graphique intégré (R6), (65 + 0 + 75) x 1,3 = 182 W <= 450 W (R7),
        // ventirad 159 mm <= 170 mm (R8). Promotion terminée : elle ne doit PAS s'afficher.
        configurations.add(configuration("Bureau Essentiel",
                "PC silencieux et économique pour la bureautique, les études et la navigation. "
                        + "Le processeur intègre la partie graphique : pas besoin de carte graphique.",
                UsagePrincipal.BUREAUTIQUE, "59.00", 4.2,
                r5_5600g, b550m, ddr4_16, null, alim450, popMini, freezer36, p3_500,
                5, aujourdhui.minusDays(60), aujourdhui.minusDays(30)));

        // Famille : graphique intégré (R6), DDR5 sur CPU et carte mère (R2), (65 + 75) x 1,3 = 182 W <= 650 W (R7)
        configurations.add(configuration("Polyvalent Famille",
                "PC familial évolutif : bureautique, photos, vidéos et petits jeux. "
                        + "Une carte graphique pourra être ajoutée plus tard (alimentation 650 W).",
                UsagePrincipal.BUREAUTIQUE, "59.00", 4.3,
                r5_7600, b650, ddr5_16, null, alim650, h5Flow, freezer36, sata_1to,
                null, null, null));

        // Jeu 1080p : CPU sans graphique intégré donc GPU obligatoire (R6), DDR4 sur CPU et carte mère (R2),
        // (65 + 145 + 75) x 1,3 = 370,5 W <= 650 W et 650 W >= 550 W recommandés (R7), GPU 197 mm <= 405 mm (R5)
        configurations.add(configuration("Gamer 1080p",
                "Pour jouer en Full HD (1080p) à plus de 60 images par seconde dans les jeux récents.",
                UsagePrincipal.JEU_1080P, "69.00", 4.5,
                i5_14400f, b760m, ddr4_32, rtx5060, alim650, popMini, freezer36, evo_1to,
                10, aujourdhui.minusDays(7), aujourdhui.plusDays(21)));

        // Jeu 1440p (scénario de démo : moins de 1 500 €) : AM5 (R1), DDR5 (R2), ATX dans boîtier ATX (R4),
        // GPU 261 mm <= 365 mm (R5), (65 + 250 + 75) x 1,3 = 507 W <= 750 W et >= 650 W recommandés (R7),
        // ventirad 159 mm <= 165 mm (R8)
        configurations.add(configuration("Gamer 1440p",
                "Le meilleur rapport qualité-prix pour jouer en 1440p avec les détails élevés.",
                UsagePrincipal.JEU_1440P, "79.00", 4.8,
                r5_7600, b650, ddr5_32, rtx5070, alim750, h5Flow, freezer36, evo_1to,
                null, null, null));

        // Jeu 4K : GPU 348 mm <= 426 mm (R5), (120 + 360 + 75) x 1,3 = 721,5 W <= 1000 W et >= 850 W (R7),
        // radiateur 360 mm <= 360 mm (R8)
        configurations.add(configuration("Gamer 4K Ultime",
                "Pour jouer en 4K avec tous les réglages au maximum. Processeur 7800X3D, le plus rapide en jeu.",
                UsagePrincipal.JEU_4K, "99.00", 4.9,
                r7_7800x3d, b650, ddr5_32, rtx5080, alim1000, o11Evo, lf360, sn850x_2to,
                null, null, null));

        // Streaming : LGA1851 (R1), DDR5 (R2), (125 + 304 + 75) x 1,3 = 655,2 W <= 850 W et >= 750 W (R7),
        // GPU 280 mm <= 355 mm (R5), radiateur 240 mm <= 360 mm (R8)
        configurations.add(configuration("Streamer Pro",
                "Jouer et diffuser en même temps : 20 cœurs pour l'encodage et 64 Go de mémoire.",
                UsagePrincipal.STREAMING, "99.00", 4.6,
                u7_265k, z890, ddr5_64, rx9070xt, alim850, north, lf240, sn850x_2to,
                null, null, null));

        // Création : 64 Go <= 192 Go et 2 barrettes <= 4 slots (R3), (170 + 250 + 75) x 1,3 = 643,5 W <= 850 W (R7),
        // ventirad 168 mm <= 170 mm (R8)
        configurations.add(configuration("Studio Création",
                "Montage vidéo 4K et rendu 3D : 16 cœurs, 64 Go de mémoire et 2 To de stockage rapide.",
                UsagePrincipal.CREATION, "99.00", 4.7,
                r9_9950x, b650, ddr5_64, rtx5070, alim850, north, nhd15, sn850x_2to,
                null, null, null));

        // Salon : carte mère ITX dans boîtier ITX (R4), 2 barrettes <= 2 slots (R3), GPU 240 mm <= 336 mm (R5),
        // (65 + 160 + 75) x 1,3 = 390 W <= 750 W et >= 500 W (R7), ventirad 70 mm <= 155 mm (R8)
        configurations.add(configuration("Salon Compact",
                "Petit PC discret pour le salon : jeux en 1080p sur la télévision, films et streaming.",
                UsagePrincipal.SALON, "79.00", 4.4,
                r5_7600, b650i, ddr5_16, rx9060xt, alim750sfx, nr200p, nhl12s, evo_1to,
                15, aujourdhui.minusDays(3), aujourdhui.plusDays(27)));

        return serviceConfiguration.saveAll(configurations);
    }

    // ---------------------------------------------------------------------------------------------
    // Clients et commandes (bloc « Meilleures ventes »)
    // ---------------------------------------------------------------------------------------------

    /**
     * Crée le compte client de démo, puis 5 clients et 8 commandes validées. Ventes obtenues : Gamer 1440p 5, Gamer 1080p 4,
     * Bureau Essentiel 3, Salon Compact 2, Gamer 4K Ultime 1.
     * Mot de passe de chaque client : « client » (le service le hache).
     *
     * @param configurations configurations du catalogue, dans l'ordre de initCatalogue
     */
    private void initCommandes(List<Configuration> configurations) {
        // Index dans la liste des configurations (ordre de création ci-dessus)
        final int bureau = 0, gamer1080 = 2, gamer1440 = 3, gamer4k = 4, salon = 7;

        // Compte client de démo, connu de toute l'équipe (carte Trello « Données de test ») : client@smartshop.fr / client.
        // Il n'a aucune commande : on peut l'utiliser pour tester la liste de souhaits et le panier « à vide ».
        // Le compte admin@smartshop.fr est créé par InitUtilisateurs.
        serviceUtilisateur.create(utilisateur("Martin", "Camille", "client@smartshop.fr", "client", Role.CLIENT));

        List<Utilisateur> clients = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            String prenom = faker.name().firstName();
            String nom = faker.name().lastName();
            // create (et non saveAll) : le service hache le mot de passe, comme dans InitUtilisateurs
            clients.add(serviceUtilisateur.create(
                    utilisateur(nom, prenom, "client" + i + "@smartshop.test", "client", Role.CLIENT)));
        }

        // Une ligne = une commande ; une configuration au plus une fois par commande (RG19)
        int[][] contenu = {
                {gamer1440, bureau},
                {gamer1440},
                {gamer1440, gamer1080},
                {gamer1080, salon},
                {gamer1440},
                {gamer1080, bureau},
                {gamer1440, salon, gamer4k},
                {gamer1080, bureau},
        };
        for (int i = 0; i < contenu.length; i++) {
            Commande commande = new Commande();
            commande.setUtilisateur(clients.get(i % clients.size()));
            commande.setStatut(StatutCommande.VALIDEE);
            // Commandes passées ces dernières semaines
            commande.setDateValidation(LocalDateTime.now().minusDays(3L * (contenu.length - i)));
            commande = serviceCommande.saveAll(List.of(commande)).getFirst();

            List<LigneCommande> lignes = new ArrayList<>();
            for (int index : contenu[i]) {
                LigneCommande ligne = new LigneCommande();
                ligne.setCommande(commande);
                ligne.setConfiguration(configurations.get(index));
                // Prix figé à la validation (RG22) : ici le prix catalogue actuel, sans promotion
                ligne.setPrixUnitairePaye(prixCalcule(configurations.get(index)));
                lignes.add(ligne);
            }
            serviceLigneCommande.saveAll(lignes);
        }
    }

    /**
     * Prix d'une configuration (RG13) : somme des prix de ses pièces + frais de montage.
     * Recalculé ici seulement pour figer le prix des commandes de test : le vrai calcul est dans le service.
     */
    private BigDecimal prixCalcule(Configuration c) {
        BigDecimal total = c.getFraisMontage();
        List<Piece> pieces = new ArrayList<>(List.of(c.getProcesseur(), c.getCarteMere(), c.getMemoire(),
                c.getAlimentation(), c.getBoitier(), c.getRefroidissement(), c.getStockage()));
        if (c.getCarteGraphique() != null) {
            pieces.add(c.getCarteGraphique());
        }
        for (Piece piece : pieces) {
            total = total.add(piece.getPrix());
        }
        return total;
    }

    // ---------------------------------------------------------------------------------------------
    // Petites méthodes de création : les seules à corriger si les entités de CRABOS diffèrent
    // ---------------------------------------------------------------------------------------------

    /** Remplit la partie commune à toutes les pièces (table piece). */
    private <P extends Piece> P piece(P piece, String nom, String prix, String marque) {
        piece.setNom(nom);
        // BigDecimal construit depuis un texte : pas d'erreur d'arrondi sur les centimes
        piece.setPrix(new BigDecimal(prix));
        piece.setMarque(marques.get(marque));
        return piece;
    }

    private Processeur processeur(String nom, String prix, String marque, String socket, boolean ddr4, boolean ddr5,
                                  int tdpW, boolean graphiqueIntegre, int nbCoeurs, double frequenceGhz) {
        Processeur p = piece(new Processeur(), nom, prix, marque);
        p.setSocket(sockets.get(socket));
        p.setSupporteDdr4(ddr4);
        p.setSupporteDdr5(ddr5);
        p.setTdpW(tdpW);
        p.setGraphiqueIntegre(graphiqueIntegre);
        p.setNbCoeurs(nbCoeurs);
        p.setFrequenceGhz(frequenceGhz);
        return p;
    }

    private CarteMere carteMere(String nom, String prix, String marque, String socket, TypeMemoire typeMemoire,
                                FormatCarteMere format, int nbSlotsRam, int ramMaxGo, String chipset) {
        CarteMere c = piece(new CarteMere(), nom, prix, marque);
        c.setSocket(sockets.get(socket));
        c.setTypeMemoire(typeMemoire);
        c.setFormat(format);
        c.setNbSlotsRam(nbSlotsRam);
        c.setRamMaxGo(ramMaxGo);
        c.setChipset(chipset);
        return c;
    }

    private Memoire memoire(String nom, String prix, String marque, TypeMemoire typeMemoire, int nbBarrettes,
                            int capaciteTotaleGo, int frequenceMhz) {
        Memoire m = piece(new Memoire(), nom, prix, marque);
        m.setTypeMemoire(typeMemoire);
        m.setNbBarrettes(nbBarrettes);
        m.setCapaciteTotaleGo(capaciteTotaleGo);
        m.setFrequenceMhz(frequenceMhz);
        return m;
    }

    private CarteGraphique carteGraphique(String nom, String prix, String marque, int longueurMm, int tdpW,
                                          int alimRecommandeeW, int vramGo) {
        CarteGraphique g = piece(new CarteGraphique(), nom, prix, marque);
        g.setLongueurMm(longueurMm);
        g.setTdpW(tdpW);
        g.setAlimRecommandeeW(alimRecommandeeW);
        g.setVramGo(vramGo);
        return g;
    }

    private Alimentation alimentation(String nom, String prix, String marque, int puissanceW, String certification) {
        Alimentation a = piece(new Alimentation(), nom, prix, marque);
        a.setPuissanceW(puissanceW);
        a.setCertification(certification);
        return a;
    }

    private Boitier boitier(String nom, String prix, String marque, FormatCarteMere formatMax, int longueurGpuMaxMm,
                            int hauteurVentiradMaxMm, int radiateurMaxMm) {
        Boitier b = piece(new Boitier(), nom, prix, marque);
        b.setFormatMax(formatMax);
        b.setLongueurGpuMaxMm(longueurGpuMaxMm);
        b.setHauteurVentiradMaxMm(hauteurVentiradMaxMm);
        b.setRadiateurMaxMm(radiateurMaxMm);
        return b;
    }

    /**
     * @param hauteurMm         hauteur du ventirad (AIR), null pour un watercooling
     * @param tailleRadiateurMm taille du radiateur (WATERCOOLING), null pour un ventirad
     * @param libellesSockets   sockets compatibles (RG8)
     */
    private Refroidissement refroidissement(String nom, String prix, String marque, TypeRefroidissement type,
                                            Integer hauteurMm, Integer tailleRadiateurMm, String... libellesSockets) {
        Refroidissement r = piece(new Refroidissement(), nom, prix, marque);
        r.setType(type);
        r.setHauteurMm(hauteurMm);
        r.setTailleRadiateurMm(tailleRadiateurMm);
        Set<Socket> compatibles = new HashSet<>();
        for (String libelle : libellesSockets) {
            compatibles.add(sockets.get(libelle));
        }
        r.setSockets(compatibles);
        return r;
    }

    private Stockage stockage(String nom, String prix, String marque, TypeStockage type, int capaciteGo) {
        Stockage s = piece(new Stockage(), nom, prix, marque);
        s.setType(type);
        s.setCapaciteGo(capaciteGo);
        return s;
    }

    /**
     * @param carteGraphique   null si le processeur a un graphique intégré (R6)
     * @param promoPourcentage null si pas de promotion ; sinon les deux dates sont obligatoires
     */
    private Configuration configuration(String nom, String description, UsagePrincipal usage, String fraisMontage,
                                        double note, Processeur processeur, CarteMere carteMere, Memoire memoire,
                                        CarteGraphique carteGraphique, Alimentation alimentation, Boitier boitier,
                                        Refroidissement refroidissement, Stockage stockage,
                                        Integer promoPourcentage, LocalDate promoDebut, LocalDate promoFin) {
        Configuration c = new Configuration();
        c.setNom(nom);
        c.setDescription(description);
        c.setUsagePrincipal(usage);
        c.setFraisMontage(new BigDecimal(fraisMontage));
        c.setNote(note);
        // Image : chemin servi par le front (fichiers à déposer par l'équipe front)
        c.setImage("/images/configurations/" + nom.toLowerCase().replace(' ', '-').replace("é", "e") + ".webp");
        c.setProcesseur(processeur);
        c.setCarteMere(carteMere);
        c.setMemoire(memoire);
        c.setCarteGraphique(carteGraphique);
        c.setAlimentation(alimentation);
        c.setBoitier(boitier);
        c.setRefroidissement(refroidissement);
        c.setStockage(stockage);
        c.setPromoPourcentage(promoPourcentage);
        c.setPromoDebut(promoDebut);
        c.setPromoFin(promoFin);
        return c;
    }

    private Utilisateur utilisateur(String nom, String prenom, String email, String motDePasse, Role role) {
        Utilisateur u = new Utilisateur();
        u.setNom(nom);
        u.setPrenom(prenom);
        u.setEmail(email);
        // Mot de passe en clair : le service le hache dans create
        u.setMotDePasse(motDePasse);
        u.setRole(role);
        return u;
    }
}
