from django.db import models
from django.contrib.auth.models import User

class Chauffeur(models.Model):
    nom = models.CharField(max_length=100)
    matricule = models.CharField(max_length=20, unique=True)
    telephone = models.CharField(max_length=20, blank=True)

    def __str__(self):
        return f"{self.nom} ({self.matricule})"

class Train(models.Model):
    GARES = [
        ('SOU_BAB', 'Sousse - Bab Jadid'), ('SOU_MOH', 'Sousse - Mohamed V'),
        ('SOU_SUD', 'Sousse - Sud'), ('SOU_ZI', 'Sousse - Zone Industrielle'),
        ('SAH_SEB', 'Sahline Sebkha'), ('SAH', 'Sahline Ville'),
        ('HOT', 'Les Hotels'), ('AER', 'Aéroport Habib Bourguiba'),
        ('FAC_1', 'Faculté 1 Monastir'), ('MON', 'Monastir'),
        ('FAC_2', 'Faculté 2 Monastir'), ('MON_ZI', 'Monastir Zone Industrielle'),
        ('FRI', 'Frina'), ('KHN', 'Khniss'), ('KSB', 'Ksibet el Mediouni'),
        ('BOU', 'Bouhjar'), ('LAM', 'Lamta'), ('SAY', 'Sayada'),
        ('KSA', 'Ksar Hellal'), ('MOK_GR', 'Moknine Gribaa'), ('MOK', 'Moknine'),
        ('MOK_ZI', 'Moknine Zone Industrielle'), ('TEB', 'Teboulba'),
        ('BEK', 'Bekalta'), ('BAG', 'Baghdadi'),
        ('MAH_ZT', 'Mahdia - Zone Touristique'), ('MAH', 'Mahdia'),
    ]
    STATUTS = [
        ('A_L_HEURE', "À l'heure"),
        ('EN_RETARD', 'En retard'),
        ('ANNULE', 'Annulé'),
    ]

    numero = models.CharField(max_length=10, unique=True, verbose_name="Numéro du Métro")
    gare_depart = models.CharField(max_length=10, choices=GARES, verbose_name="Gare de départ")
    gare_arrivee = models.CharField(max_length=10, choices=GARES, verbose_name="Gare d'arrivée")
    vitesse = models.IntegerField(default=0, verbose_name="Vitesse actuelle (km/h)")
    statut = models.CharField(max_length=15, choices=STATUTS, default='A_L_HEURE')
    chauffeur = models.ForeignKey(Chauffeur, on_delete=models.SET_NULL, null=True, blank=True)
    retard_minutes = models.IntegerField(default=0, verbose_name="Retard (minutes)")

    def __str__(self):
        return f"Métro {self.numero}"

class Message(models.Model):
    auteur = models.ForeignKey(User, on_delete=models.CASCADE)
    contenu = models.TextField()
    date_envoi = models.DateTimeField(auto_now_add=True)

    def __str__(self):
        return f"Message de {self.auteur.username}"

class Actualite(models.Model):
    CATEGORIES = [
        ('INFO', 'Information'),
        ('ALERTE', 'Alerte'),
        ('TRAVAUX', 'Travaux'),
        ('PROMO', 'Promotion'),
    ]
    titre = models.CharField(max_length=200)
    contenu = models.TextField()
    categorie = models.CharField(max_length=10, choices=CATEGORIES, default='INFO')
    date_publication = models.DateTimeField(auto_now_add=True)
    publiee = models.BooleanField(default=True)

    class Meta:
        ordering = ['-date_publication']

    def __str__(self):
        return self.titre