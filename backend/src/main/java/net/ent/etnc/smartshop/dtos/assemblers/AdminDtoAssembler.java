package net.ent.etnc.smartshop.dtos.assemblers;

import lombok.RequiredArgsConstructor;
import net.ent.etnc.smartshop.dtos.admin.*;
import net.ent.etnc.smartshop.models.entities.*;
import net.ent.etnc.smartshop.models.entities.references.TypePiece;
import net.ent.etnc.smartshop.models.entities.references.TypeRefroidissement;
import net.ent.etnc.smartshop.models.repository.MarqueRepository;
import net.ent.etnc.smartshop.models.repository.SocketRepository;
import net.ent.etnc.smartshop.models.services.PrixService;
import net.ent.etnc.smartshop.models.services.exception.ServiceException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Passage entité <-> DTO pour l'administration (/api/admin).
 * <p>
 * Sens DTO -> entité : on remplit une entité existante (PUT) ou neuve (POST) avec les champs du DTO.
 * Les champs propres au type de pièce sont obligatoires : s'il en manque un, ServiceException (réponse 400)
 * avec un message lisible par l'administrateur.
 */
@Component
@RequiredArgsConstructor
public class AdminDtoAssembler {

    private final MarqueRepository marqueRepository;
    private final SocketRepository socketRepository;
    private final PrixService prixService;

    // ---------------------------------------------------------------------------------------------
    // Référentiels
    // ---------------------------------------------------------------------------------------------

    public ReferenceDto toDto(Marque marque) {
        return new ReferenceDto(marque.getId(), marque.getNom());
    }

    public ReferenceDto toDto(Socket socket) {
        return new ReferenceDto(socket.getId(), socket.getLibelle());
    }

    // ---------------------------------------------------------------------------------------------
    // Pièces
    // ---------------------------------------------------------------------------------------------

    /**
     * @param type type choisi dans le formulaire
     * @return une pièce vide du bon type (une classe Java par type : héritage JOINED)
     */
    public Piece nouvellePiece(TypePiece type) {
        return switch (type) {
            case PROCESSEUR -> new Processeur();
            case CARTE_MERE -> new CarteMere();
            case MEMOIRE -> new Memoire();
            case CARTE_GRAPHIQUE -> new CarteGraphique();
            case ALIMENTATION -> new Alimentation();
            case BOITIER -> new Boitier();
            case REFROIDISSEMENT -> new Refroidissement();
            case STOCKAGE -> new Stockage();
        };
    }

    /**
     * Recopie le DTO dans la pièce : partie commune, puis champs du type.
     *
     * @throws ServiceException si une marque, un socket ou un champ du type manque
     */
    public void remplir(PieceAdminDto dto, Piece piece) {
        piece.setNom(dto.getNom());
        piece.setPrix(dto.getPrix());
        piece.setImage(dto.getImage());
        piece.setMarque(marqueRepository.findById(dto.getIdMarque())
                .orElseThrow(() -> new ServiceException("Marque inconnue : " + dto.getIdMarque())));

        // « switch sur le type » : instanceof avec variable (Java 16+) évite un cast à la main
        if (piece instanceof Processeur p) {
            p.setSocket(socket(dto.getIdSocket()));
            p.setSupporteDdr4(obligatoire(dto.getSupporteDdr4(), "Indiquez si le processeur supporte la DDR4"));
            p.setSupporteDdr5(obligatoire(dto.getSupporteDdr5(), "Indiquez si le processeur supporte la DDR5"));
            if (!p.isSupporteDdr4() && !p.isSupporteDdr5()) {
                throw new ServiceException("Le processeur doit supporter la DDR4, la DDR5 ou les deux (RG9)");
            }
            p.setTdpW(obligatoire(dto.getTdpW(), "Le TDP du processeur est obligatoire"));
            p.setGraphiqueIntegre(obligatoire(dto.getGraphiqueIntegre(), "Indiquez si le processeur a une partie graphique"));
            p.setNbCoeurs(obligatoire(dto.getNbCoeurs(), "Le nombre de cœurs est obligatoire"));
            p.setFrequenceGhz(obligatoire(dto.getFrequenceGhz(), "La fréquence du processeur est obligatoire"));
        } else if (piece instanceof CarteMere c) {
            c.setSocket(socket(dto.getIdSocket()));
            c.setTypeMemoire(obligatoire(dto.getTypeMemoire(), "Le type de mémoire est obligatoire"));
            c.setFormat(obligatoire(dto.getFormat(), "Le format de la carte mère est obligatoire"));
            c.setNbSlotsRam(obligatoire(dto.getNbSlotsRam(), "Le nombre d'emplacements mémoire est obligatoire"));
            c.setRamMaxGo(obligatoire(dto.getRamMaxGo(), "La mémoire maximale est obligatoire"));
            c.setChipset(obligatoire(dto.getChipset(), "Le chipset est obligatoire"));
        } else if (piece instanceof Memoire m) {
            m.setTypeMemoire(obligatoire(dto.getTypeMemoire(), "Le type de mémoire est obligatoire"));
            m.setNbBarrettes(obligatoire(dto.getNbBarrettes(), "Le nombre de barrettes est obligatoire"));
            m.setCapaciteTotaleGo(obligatoire(dto.getCapaciteTotaleGo(), "La capacité totale est obligatoire"));
            m.setFrequenceMhz(obligatoire(dto.getFrequenceMhz(), "La fréquence de la mémoire est obligatoire"));
        } else if (piece instanceof CarteGraphique g) {
            g.setLongueurMm(obligatoire(dto.getLongueurMm(), "La longueur de la carte graphique est obligatoire"));
            g.setTdpW(obligatoire(dto.getTdpW(), "Le TDP de la carte graphique est obligatoire"));
            g.setAlimRecommandeeW(obligatoire(dto.getAlimRecommandeeW(), "L'alimentation recommandée est obligatoire"));
            g.setVramGo(obligatoire(dto.getVramGo(), "La mémoire vidéo est obligatoire"));
        } else if (piece instanceof Alimentation a) {
            a.setPuissanceW(obligatoire(dto.getPuissanceW(), "La puissance est obligatoire"));
            a.setCertification(obligatoire(dto.getCertification(), "La certification est obligatoire"));
        } else if (piece instanceof Boitier b) {
            b.setFormatMax(obligatoire(dto.getFormatMax(), "Le format maximal est obligatoire"));
            b.setLongueurGpuMaxMm(obligatoire(dto.getLongueurGpuMaxMm(), "La longueur maximale de carte graphique est obligatoire"));
            b.setHauteurVentiradMaxMm(obligatoire(dto.getHauteurVentiradMaxMm(), "La hauteur maximale de ventirad est obligatoire"));
            b.setRadiateurMaxMm(obligatoire(dto.getRadiateurMaxMm(), "La taille maximale de radiateur est obligatoire"));
        } else if (piece instanceof Refroidissement r) {
            remplirRefroidissement(dto, r);
        } else if (piece instanceof Stockage s) {
            s.setTypeStockage(obligatoire(dto.getTypeStockage(), "Le type de stockage est obligatoire"));
            s.setCapaciteGo(obligatoire(dto.getCapaciteGo(), "La capacité est obligatoire"));
        }
    }

    /** Ventirad : hauteur obligatoire ; watercooling : taille du radiateur obligatoire ; au moins un socket (RG8). */
    private void remplirRefroidissement(PieceAdminDto dto, Refroidissement r) {
        r.setTypeRefroidissement(obligatoire(dto.getTypeRefroidissement(), "Le type de refroidissement est obligatoire"));
        if (r.getTypeRefroidissement() == TypeRefroidissement.AIR) {
            r.setHauteurMm(obligatoire(dto.getHauteurMm(), "La hauteur du ventirad est obligatoire"));
            r.setTailleRadiateurMm(null);
        } else {
            r.setTailleRadiateurMm(obligatoire(dto.getTailleRadiateurMm(), "La taille du radiateur est obligatoire"));
            r.setHauteurMm(null);
        }
        if (dto.getIdsSockets() == null || dto.getIdsSockets().isEmpty()) {
            throw new ServiceException("Choisissez au moins un socket compatible (RG8)");
        }
        // PUT : on remplace la liste des sockets par celle du formulaire
        r.viderSockets();
        dto.getIdsSockets().forEach(id -> r.ajouterSocket(socket(id)));
    }

    public PieceAdminDto toDto(Piece piece) {
        PieceAdminDto.PieceAdminDtoBuilder dto = PieceAdminDto.builder()
                .id(piece.getId())
                .type(piece.getTypePiece())
                .nom(piece.getNom())
                .prix(piece.getPrix())
                .image(piece.getImage())
                .idMarque(piece.getMarque().getId())
                .marque(piece.getMarque().getNom())
                .supprime(piece.isSupprime());
        if (piece instanceof Processeur p) {
            dto.idSocket(p.getSocket().getId()).socket(p.getSocket().getLibelle())
                    .supporteDdr4(p.isSupporteDdr4()).supporteDdr5(p.isSupporteDdr5())
                    .tdpW(p.getTdpW()).graphiqueIntegre(p.isGraphiqueIntegre())
                    .nbCoeurs(p.getNbCoeurs()).frequenceGhz(p.getFrequenceGhz());
        } else if (piece instanceof CarteMere c) {
            dto.idSocket(c.getSocket().getId()).socket(c.getSocket().getLibelle())
                    .typeMemoire(c.getTypeMemoire()).format(c.getFormat())
                    .nbSlotsRam(c.getNbSlotsRam()).ramMaxGo(c.getRamMaxGo()).chipset(c.getChipset());
        } else if (piece instanceof Memoire m) {
            dto.typeMemoire(m.getTypeMemoire()).nbBarrettes(m.getNbBarrettes())
                    .capaciteTotaleGo(m.getCapaciteTotaleGo()).frequenceMhz(m.getFrequenceMhz());
        } else if (piece instanceof CarteGraphique g) {
            dto.longueurMm(g.getLongueurMm()).tdpW(g.getTdpW())
                    .alimRecommandeeW(g.getAlimRecommandeeW()).vramGo(g.getVramGo());
        } else if (piece instanceof Alimentation a) {
            dto.puissanceW(a.getPuissanceW()).certification(a.getCertification());
        } else if (piece instanceof Boitier b) {
            dto.formatMax(b.getFormatMax()).longueurGpuMaxMm(b.getLongueurGpuMaxMm())
                    .hauteurVentiradMaxMm(b.getHauteurVentiradMaxMm()).radiateurMaxMm(b.getRadiateurMaxMm());
        } else if (piece instanceof Refroidissement r) {
            dto.typeRefroidissement(r.getTypeRefroidissement()).hauteurMm(r.getHauteurMm())
                    .tailleRadiateurMm(r.getTailleRadiateurMm())
                    .idsSockets(r.getSockets().stream().map(Socket::getId).collect(Collectors.toSet()));
        } else if (piece instanceof Stockage s) {
            dto.typeStockage(s.getTypeStockage()).capaciteGo(s.getCapaciteGo());
        }
        return dto.build();
    }

    // ---------------------------------------------------------------------------------------------
    // Configurations
    // ---------------------------------------------------------------------------------------------

    /**
     * Recopie les champs simples du DTO (les pièces sont recherchées et contrôlées par le service).
     */
    public void remplir(ConfigAdminDto dto, Configuration c) {
        c.setNom(dto.getNom());
        c.setDescription(dto.getDescription());
        c.setUsagePrincipal(dto.getUsagePrincipal());
        c.setImage(dto.getImage());
        c.setFraisMontage(dto.getFraisMontage());
        c.setNote(dto.getNote());
        c.setPromoPourcentage(dto.getPromoPourcentage());
        c.setPromoDebut(dto.getPromoDebut());
        c.setPromoFin(dto.getPromoFin());
    }

    public ConfigAdminDto toDto(Configuration c) {
        return ConfigAdminDto.builder()
                .id(c.getId())
                .nom(c.getNom())
                .description(c.getDescription())
                .usagePrincipal(c.getUsagePrincipal())
                .image(c.getImage())
                .fraisMontage(c.getFraisMontage())
                .note(c.getNote())
                .promoPourcentage(c.getPromoPourcentage())
                .promoDebut(c.getPromoDebut())
                .promoFin(c.getPromoFin())
                .idProcesseur(c.getProcesseur().getId())
                .idCarteMere(c.getCarteMere().getId())
                .idMemoire(c.getMemoire().getId())
                .idCarteGraphique(c.getCarteGraphique() == null ? null : c.getCarteGraphique().getId())
                .idAlimentation(c.getAlimentation().getId())
                .idBoitier(c.getBoitier().getId())
                .idRefroidissement(c.getRefroidissement().getId())
                .idStockage(c.getStockage().getId())
                .prixTotal(prixService.prixTotal(c))
                .incomplete(prixService.estIncomplete(c))
                .supprime(c.isSupprime())
                .build();
    }

    // ---------------------------------------------------------------------------------------------
    // Commandes et utilisateurs
    // ---------------------------------------------------------------------------------------------

    public CommandeAdminDto toDto(Commande commande) {
        List<CommandeAdminDto.Ligne> lignes = commande.getLignes().stream()
                .sorted(Comparator.comparing(l -> l.getConfiguration().getId()))
                .map(l -> new CommandeAdminDto.Ligne(l.getConfiguration().getId(), l.getConfiguration().getNom(),
                        l.getPrixUnitairePaye()))
                .toList();
        BigDecimal total = lignes.stream()
                .map(CommandeAdminDto.Ligne::getPrixUnitairePaye)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return CommandeAdminDto.builder()
                .id(commande.getId())
                .client(commande.getUtilisateur().getEmail())
                .dateValidation(commande.getDateValidation())
                .lignes(lignes)
                .total(total)
                .build();
    }

    public UtilisateurAdminDto toDto(Utilisateur u) {
        return new UtilisateurAdminDto(u.getId(), u.getNom(), u.getPrenom(), u.getEmail(), u.getRole(), u.isActif());
    }

    // ---------------------------------------------------------------------------------------------
    // Outils
    // ---------------------------------------------------------------------------------------------

    private Socket socket(Long id) {
        obligatoire(id, "Le socket est obligatoire");
        return socketRepository.findById(id).orElseThrow(() -> new ServiceException("Socket inconnu : " + id));
    }

    /**
     * @return la valeur si elle est remplie
     * @throws ServiceException avec le message, si elle est vide
     */
    private static <T> T obligatoire(T valeur, String message) {
        if (valeur == null || (valeur instanceof String s && s.isBlank())) {
            throw new ServiceException(message);
        }
        return valeur;
    }
}
