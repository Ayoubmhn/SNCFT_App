from django import forms
from django.contrib.auth.models import User
from django.contrib.auth.forms import UserCreationForm
from .models import Train, Chauffeur, Actualite

class RegisterForm(UserCreationForm):
    email = forms.EmailField(
        required=True,
        widget=forms.EmailInput(attrs={'class': 'form-input', 'placeholder': 'votre@email.com'})
    )
    class Meta:
        model = User
        fields = ['username', 'email', 'password1', 'password2']
        widgets = {
            'username': forms.TextInput(attrs={'class': 'form-input', 'placeholder': 'Choisissez un identifiant'}),
        }
    def __init__(self, *args, **kwargs):
        super().__init__(*args, **kwargs)
        self.fields['password1'].widget = forms.PasswordInput(attrs={'class': 'form-input', 'placeholder': '••••••••'})
        self.fields['password2'].widget = forms.PasswordInput(attrs={'class': 'form-input', 'placeholder': 'Répétez le mot de passe'})
        # Messages d'aide en français
        self.fields['username'].help_text = "Lettres, chiffres et @/./+/-/_ uniquement."
        self.fields['password1'].help_text = "8 caractères minimum, pas uniquement des chiffres."
        self.fields['password2'].help_text = ""

class TrainForm(forms.ModelForm):
    class Meta:
        model = Train
        fields = ['numero', 'gare_depart', 'gare_arrivee', 'vitesse', 'statut', 'chauffeur', 'retard_minutes']
        widgets = {
            'numero':         forms.TextInput(attrs={'class': 'form-input', 'placeholder': 'Ex: M-01'}),
            'gare_depart':    forms.Select(attrs={'class': 'form-input'}),
            'gare_arrivee':   forms.Select(attrs={'class': 'form-input'}),
            'vitesse':        forms.NumberInput(attrs={'class': 'form-input'}),
            'statut':         forms.Select(attrs={'class': 'form-input'}),
            'chauffeur':      forms.Select(attrs={'class': 'form-input'}),
            'retard_minutes': forms.NumberInput(attrs={'class': 'form-input'}),
        }

class ChauffeurForm(forms.ModelForm):
    class Meta:
        model = Chauffeur
        fields = ['nom', 'matricule', 'telephone']
        widgets = {
            'nom':       forms.TextInput(attrs={'class': 'form-input', 'placeholder': 'Nom complet'}),
            'matricule': forms.TextInput(attrs={'class': 'form-input', 'placeholder': 'Ex: CH-001'}),
            'telephone': forms.TextInput(attrs={'class': 'form-input', 'placeholder': '+216 XX XXX XXX'}),
        }

class ActualiteForm(forms.ModelForm):
    class Meta:
        model = Actualite
        fields = ['titre', 'contenu', 'categorie', 'publiee']
        widgets = {
            'titre':     forms.TextInput(attrs={'class': 'form-input'}),
            'contenu':   forms.Textarea(attrs={'class': 'form-input', 'rows': 4}),
            'categorie': forms.Select(attrs={'class': 'form-input'}),
            'publiee':   forms.CheckboxInput(attrs={'class': 'form-checkbox'}),
        }