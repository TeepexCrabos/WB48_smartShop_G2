// Règles de vérification partagées par les formulaires (connexion, création de compte).

// Format simple d'un e-mail : du texte, un @, du texte, un point, du texte
export const EMAIL_FORMAT = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

// Longueur minimale d'un mot de passe à la création du compte
export const PASSWORD_MIN_LENGTH = 8;
