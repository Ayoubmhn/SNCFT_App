from django.contrib import admin
from .models import Train, Chauffeur, Actualite, Message

@admin.register(Train)
class TrainAdmin(admin.ModelAdmin):
    list_display = ('numero', 'gare_depart', 'gare_arrivee', 'statut', 'retard_minutes', 'chauffeur')
    list_filter = ('statut',)
    search_fields = ('numero',)

@admin.register(Chauffeur)
class ChauffeurAdmin(admin.ModelAdmin):
    list_display = ('nom', 'matricule', 'telephone')

@admin.register(Actualite)
class ActualiteAdmin(admin.ModelAdmin):
    list_display = ('titre', 'categorie', 'publiee', 'date_publication')
    list_filter = ('categorie', 'publiee')

@admin.register(Message)
class MessageAdmin(admin.ModelAdmin):
    list_display = ('auteur', 'date_envoi')