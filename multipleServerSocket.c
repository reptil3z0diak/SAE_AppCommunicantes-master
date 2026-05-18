#include <ctype.h>
#include <signal.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#ifdef _WIN32
#include <winsock2.h>
#include <ws2tcpip.h>
#pragma comment(lib, "Ws2_32.lib")
typedef SOCKET socket_t;
#define CLOSESOCKET closesocket
#else
#include <netinet/in.h>
#include <sys/socket.h>
#include <sys/types.h>
#include <unistd.h>
typedef int socket_t;
#define CLOSESOCKET close
#endif

#define BUFFER_SIZE 1024

socket_t sockfd;

typedef struct EnregistrementPresence {
    char groupe[128];
    char id_etudiant[128];
    char statut[16];
    struct EnregistrementPresence *suivant;
} EnregistrementPresence;

static void retirer_saut_de_ligne(char *valeur) {
    valeur[strcspn(valeur, "\r\n")] = 0;
}

static void initialiser_reseau(void) {
#ifdef _WIN32
    WSADATA wsa_data;
    if (WSAStartup(MAKEWORD(2, 2), &wsa_data) != 0) {
        fprintf(stderr, "WSAStartup a echoue\n");
        exit(1);
    }
#endif
}

static void nettoyer_reseau(void) {
#ifdef _WIN32
    WSACleanup();
#endif
}

static char *decouper_suivant(char **entree, const char *separateur) {
    char *debut;
    char *position_separateur;

    if (entree == NULL || *entree == NULL) {
        return NULL;
    }

    debut = *entree;
    position_separateur = strstr(debut, separateur);
    if (position_separateur == NULL) {
        *entree = NULL;
        return debut;
    }

    *position_separateur = '\0';
    *entree = position_separateur + strlen(separateur);
    return debut;
}

static int nom_groupe_valide(const char *groupe) {
    size_t index;

    if (groupe[0] == '\0') {
        return 0;
    }

    for (index = 0; groupe[index] != '\0'; index++) {
        if (!isalnum((unsigned char) groupe[index]) && groupe[index] != '_' && groupe[index] != '-') {
            return 0;
        }
    }

    return 1;
}

static int ecrire_tout(socket_t sock, const char *tampon, size_t longueur) {
    size_t total = 0;

    while (total < longueur) {
        int nombre_envoye = send(sock, tampon + total, (int) (longueur - total), 0);
        if (nombre_envoye <= 0) {
            return -1;
        }
        total += (size_t) nombre_envoye;
    }

    return 0;
}

static int envoyer_ligne(socket_t sock, const char *ligne) {
    if (ecrire_tout(sock, ligne, strlen(ligne)) < 0) {
        return -1;
    }

    return ecrire_tout(sock, "\n", 1);
}

static int lire_ligne(socket_t sock, char *tampon, size_t taille) {
    size_t index = 0;

    while (index + 1 < taille) {
        char caractere_courant;
        int nombre_lu = recv(sock, &caractere_courant, 1, 0);

        if (nombre_lu <= 0) {
            if (index == 0) {
                return -1;
            }
            break;
        }

        if (caractere_courant == '\n') {
            break;
        }

        if (caractere_courant != '\r') {
            tampon[index++] = caractere_courant;
        }
    }

    tampon[index] = '\0';
    return (int) index;
}

static EnregistrementPresence *trouver_enregistrement(EnregistrementPresence *enregistrements, const char *groupe, const char *id_etudiant) {
    while (enregistrements != NULL) {
        if (strcmp(enregistrements->groupe, groupe) == 0 && strcmp(enregistrements->id_etudiant, id_etudiant) == 0) {
            return enregistrements;
        }
        enregistrements = enregistrements->suivant;
    }

    return NULL;
}

static const char *obtenir_statut(EnregistrementPresence *enregistrements, const char *groupe, const char *id_etudiant) {
    EnregistrementPresence *enregistrement = trouver_enregistrement(enregistrements, groupe, id_etudiant);
    if (enregistrement == NULL) {
        return "UNKNOWN";
    }

    return enregistrement->statut;
}

static void definir_statut(EnregistrementPresence **enregistrements, const char *groupe, const char *id_etudiant, const char *statut) {
    EnregistrementPresence *enregistrement = trouver_enregistrement(*enregistrements, groupe, id_etudiant);

    if (enregistrement == NULL) {
        enregistrement = malloc(sizeof(EnregistrementPresence));
        if (enregistrement == NULL) {
            perror("Erreur d'allocation memoire");
            exit(1);
        }

        snprintf(enregistrement->groupe, sizeof(enregistrement->groupe), "%s", groupe);
        snprintf(enregistrement->id_etudiant, sizeof(enregistrement->id_etudiant), "%s", id_etudiant);
        enregistrement->suivant = *enregistrements;
        *enregistrements = enregistrement;
    }

    snprintf(enregistrement->statut, sizeof(enregistrement->statut), "%s", statut);
}

static void liberer_enregistrements(EnregistrementPresence *enregistrements) {
    while (enregistrements != NULL) {
        EnregistrementPresence *suivant = enregistrements->suivant;
        free(enregistrements);
        enregistrements = suivant;
    }
}

static void fermer_socket(int numero_signal) {
    (void) numero_signal;
    printf("\nFermeture du serveur\n");
    CLOSESOCKET(sockfd);
    nettoyer_reseau();
    exit(0);
}

static void envoyer_erreur(socket_t sock, const char *message) {
    char reponse[BUFFER_SIZE];
    snprintf(reponse, sizeof(reponse), "ERROR|%s", message);
    envoyer_ligne(sock, reponse);
}

static void envoyer_ok(socket_t sock, const char *message) {
    char reponse[BUFFER_SIZE];
    snprintf(reponse, sizeof(reponse), "OK|%s", message);
    envoyer_ligne(sock, reponse);
}

static void envoyer_groupe(socket_t sock, const char *groupe, EnregistrementPresence *enregistrements) {
    char chemin_fichier[256];
    char ligne[BUFFER_SIZE];
    char reponse[BUFFER_SIZE];
    FILE *file;

    if (!nom_groupe_valide(groupe)) {
        envoyer_erreur(sock, "Nom de groupe invalide");
        return;
    }

    snprintf(chemin_fichier, sizeof(chemin_fichier), "CSV/%s.csv", groupe);
    file = fopen(chemin_fichier, "r");

    if (file == NULL) {
        envoyer_erreur(sock, "Groupe introuvable");
        return;
    }

    snprintf(reponse, sizeof(reponse), "BEGIN|%s", groupe);
    if (envoyer_ligne(sock, reponse) < 0) {
        fclose(file);
        return;
    }

    fgets(ligne, sizeof(ligne), file);

    while (fgets(ligne, sizeof(ligne), file) != NULL) {
        char *curseur = ligne;
        char *jeton;
        int colonne = 1;
        char id_etudiant[128] = "";
        char nom[128] = "";
        char prenom[128] = "";

        while ((jeton = decouper_suivant(&curseur, ";")) != NULL) {
            retirer_saut_de_ligne(jeton);
            if (colonne == 1) {
                snprintf(id_etudiant, sizeof(id_etudiant), "%s", jeton);
            } else if (colonne == 5) {
                snprintf(nom, sizeof(nom), "%s", jeton);
            } else if (colonne == 7) {
                snprintf(prenom, sizeof(prenom), "%s", jeton);
            }
            colonne++;
        }

        if (id_etudiant[0] == '\0') {
            continue;
        }

        snprintf(
            reponse,
            sizeof(reponse),
            "STUDENT|%s|%s|%s|%s",
            id_etudiant,
            prenom,
            nom,
            obtenir_statut(enregistrements, groupe, id_etudiant)
        );

        if (envoyer_ligne(sock, reponse) < 0) {
            fclose(file);
            return;
        }
    }

    fclose(file);
    envoyer_ligne(sock, "END");
}

static void traiter_marquage(socket_t sock, char *charge_utile, EnregistrementPresence **enregistrements) {
    char *groupe = decouper_suivant(&charge_utile, "|");
    char *id_etudiant = decouper_suivant(&charge_utile, "|");
    char *statut = decouper_suivant(&charge_utile, "|");

    if (groupe == NULL || id_etudiant == NULL || statut == NULL) {
        envoyer_erreur(sock, "Commande MARK incomplete");
        return;
    }

    if (!nom_groupe_valide(groupe)) {
        envoyer_erreur(sock, "Nom de groupe invalide");
        return;
    }

    if (strcmp(statut, "PRESENT") != 0 && strcmp(statut, "ABSENT") != 0) {
        envoyer_erreur(sock, "Statut d'appel invalide");
        return;
    }

    definir_statut(enregistrements, groupe, id_etudiant, statut);
    envoyer_ok(sock, "Attendance updated");
}

static void traiter_client(socket_t sock) {
    char tampon[BUFFER_SIZE];
    EnregistrementPresence *enregistrements = NULL;

    while (1) {
        int nombre_lu = lire_ligne(sock, tampon, sizeof(tampon));
        if (nombre_lu < 0) {
            printf("Un client s'est deconnecte.\n");
            break;
        }

        if (strcmp(tampon, "QUIT") == 0) {
            envoyer_ok(sock, "Bye");
            break;
        }

        if (strncmp(tampon, "GET|", 4) == 0) {
            envoyer_groupe(sock, tampon + 4, enregistrements);
            continue;
        }

        if (strncmp(tampon, "MARK|", 5) == 0) {
            traiter_marquage(sock, tampon + 5, &enregistrements);
            continue;
        }

        envoyer_erreur(sock, "Commande inconnue");
    }

    liberer_enregistrements(enregistrements);
}

static void demarrer_serveur(short numero_port) {
    struct sockaddr_in adresse_serveur;
    int activer_reutilisation = 1;

    initialiser_reseau();

    sockfd = socket(PF_INET, SOCK_STREAM, 0);
#ifdef _WIN32
    if (sockfd == INVALID_SOCKET) {
#else
    if (sockfd < 0) {
#endif
        perror("Erreur lors de l'ouverture du socket");
        exit(1);
    }

    setsockopt(sockfd, SOL_SOCKET, SO_REUSEADDR, (const char *) &activer_reutilisation, sizeof(activer_reutilisation));

    memset((char *) &adresse_serveur, 0, sizeof(adresse_serveur));
    adresse_serveur.sin_family = AF_INET;
    adresse_serveur.sin_addr.s_addr = htonl(INADDR_ANY);
    adresse_serveur.sin_port = htons(numero_port);

    if (bind(sockfd, (struct sockaddr *) &adresse_serveur, sizeof(adresse_serveur)) < 0) {
        perror("Erreur lors du bind");
        exit(1);
    }

    listen(sockfd, 5);
    printf("Serveur demarre sur le port %d\n", numero_port);
}

static void attendre_clients(void) {
    socket_t socket_client;
    struct sockaddr_in adresse_client;
#ifdef _WIN32
    int taille_client;
#else
    socklen_t taille_client;
    pid_t pid;
#endif

    taille_client = sizeof(adresse_client);

    while (1) {
        socket_client = accept(sockfd, (struct sockaddr *) &adresse_client, &taille_client);
#ifdef _WIN32
        if (socket_client == INVALID_SOCKET) {
#else
        if (socket_client < 0) {
#endif
            perror("Erreur lors de l'acceptation de la connexion");
            continue;
        }

#ifdef _WIN32
        printf("Nouvelle connexion recue.\n");
        traiter_client(socket_client);
        CLOSESOCKET(socket_client);
#else
        pid = fork();
        if (pid == 0) {
            CLOSESOCKET(sockfd);
            printf("Nouvelle connexion recue.\n");
            traiter_client(socket_client);
            CLOSESOCKET(socket_client);
            exit(0);
        }

        CLOSESOCKET(socket_client);
#endif
    }
}

int main(int argc, char *argv[]) {
    int port_parse;

    if (argc != 2) {
        fprintf(stderr, "Usage: %s <port>\n", argv[0]);
        return 1;
    }

    port_parse = atoi(argv[1]);
    if (port_parse <= 0 || port_parse > 65535) {
        fprintf(stderr, "Port invalide: %s\n", argv[1]);
        return 1;
    }

    signal(SIGINT, fermer_socket);
#ifndef _WIN32
    signal(SIGCHLD, SIG_IGN);
#endif
    demarrer_serveur((short) port_parse);
    attendre_clients();
    return 0;
}
