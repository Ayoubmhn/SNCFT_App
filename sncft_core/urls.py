from django.contrib import admin
from django.urls import path
from gestion_trains import views

urlpatterns = [
    path('django-admin/', admin.site.urls),
    path('', views.home, name='home'),
    path('login/', views.login_view, name='login'),
    path('logout/', views.logout_view, name='logout'),
    path('register/', views.register_view, name='register'),
    path('suivi/', views.suivi_trains, name='suivi_trains'),
    path('mon-compte/', views.user_dashboard, name='user_dashboard'),
    path('chat/', views.chat_public, name='chat_public'),

    # Admin custom
    path('admin-custom/', views.admin_custom, name='admin_custom'),

    # Trains
    path('admin-custom/train/ajouter/', views.add_train, name='add_train'),
    path('admin-custom/train/modifier/<int:pk>/', views.edit_train, name='edit_train'),
    path('admin-custom/train/supprimer/<int:pk>/', views.delete_train, name='delete_train'),

    # Chauffeurs
    path('admin-custom/chauffeur/ajouter/', views.add_chauffeur, name='add_chauffeur'),
    path('admin-custom/chauffeur/modifier/<int:pk>/', views.edit_chauffeur, name='edit_chauffeur'),
    path('admin-custom/chauffeur/supprimer/<int:pk>/', views.delete_chauffeur, name='delete_chauffeur'),

    # Actualités
    path('admin-custom/actualite/ajouter/', views.add_actualite, name='add_actualite'),
    path('admin-custom/actualite/modifier/<int:pk>/', views.edit_actualite, name='edit_actualite'),
    path('admin-custom/actualite/supprimer/<int:pk>/', views.delete_actualite, name='delete_actualite'),

    # Utilisateurs
    path('admin-custom/user/toggle/<int:pk>/', views.toggle_user_status, name='toggle_user'),
    path('admin-custom/user/supprimer/<int:pk>/', views.delete_user, name='delete_user'),
]