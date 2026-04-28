from django.shortcuts import render, redirect, get_object_or_404
from django.contrib.auth import authenticate, login, logout
from django.contrib.auth.decorators import login_required, user_passes_test
from django.contrib.auth.models import User
from django.contrib import messages
from .models import Train, Message, Chauffeur, Actualite
from .forms import TrainForm, ChauffeurForm, ActualiteForm, RegisterForm


def is_admin(user):
    return user.is_authenticated and user.is_staff


# ── AUTH ──────────────────────────────────────────────────────

def login_view(request):
    if request.user.is_authenticated:
        return redirect('admin_custom' if request.user.is_staff else 'user_dashboard')
    if request.method == 'POST':
        username = request.POST.get('username')
        password = request.POST.get('password')
        user = authenticate(request, username=username, password=password)
        if user:
            login(request, user)
            return redirect('admin_custom' if user.is_staff else 'user_dashboard')
        else:
            messages.error(request, "Identifiants incorrects.")
    return render(request, 'registration/login.html')


def logout_view(request):
    logout(request)
    return redirect('home')


def register_view(request):
    if request.user.is_authenticated:
        return redirect('user_dashboard')
    form = RegisterForm(request.POST or None)
    if request.method == 'POST':
        if form.is_valid():
            user = form.save()
            login(request, user)
            messages.success(request, f"Bienvenue {user.username} ! Votre compte a été créé.")
            return redirect('user_dashboard')
        else:
            messages.error(request, "Veuillez corriger les erreurs ci-dessous.")
    return render(request, 'registration/register.html', {'form': form})


# ── PUBLIC ────────────────────────────────────────────────────

def home(request):
    actualites = Actualite.objects.filter(publiee=True)
    trains = Train.objects.all()[:4]
    return render(request, 'gestion_trains/home.html', {
        'actualites': actualites,
        'trains': trains,
    })


def suivi_trains(request):
    query = request.GET.get('q', '')
    trains = Train.objects.select_related('chauffeur').all()
    if query:
        trains = trains.filter(numero__icontains=query) | \
                 trains.filter(gare_depart__icontains=query) | \
                 trains.filter(gare_arrivee__icontains=query)
    return render(request, 'gestion_trains/suivi.html', {'trains': trains, 'query': query})


# ── CLIENT ────────────────────────────────────────────────────

@login_required(login_url='login')
def user_dashboard(request):
    trains = Train.objects.all()
    actualites = Actualite.objects.filter(publiee=True)[:5]
    return render(request, 'gestion_trains/user_dashboard.html', {
        'trains': trains,
        'actualites': actualites,
    })


# ── CHAT ──────────────────────────────────────────────────────

@login_required(login_url='login')
def chat_public(request):
    if request.method == 'POST':
        contenu = request.POST.get('contenu')
        if contenu:
            Message.objects.create(auteur=request.user, contenu=contenu)
        return redirect('chat_public')
    msgs = Message.objects.select_related('auteur').all().order_by('-date_envoi')[:50]
    return render(request, 'gestion_trains/chat.html', {'messages': msgs})


# ── ADMIN CUSTOM ──────────────────────────────────────────────

@user_passes_test(is_admin, login_url='login')
def admin_custom(request):
    trains       = Train.objects.select_related('chauffeur').all()
    chauffeurs   = Chauffeur.objects.all()
    utilisateurs = User.objects.all()
    actualites   = Actualite.objects.all()
    return render(request, 'gestion_trains/admin_custom.html', {
        'trains': trains,
        'chauffeurs': chauffeurs,
        'utilisateurs': utilisateurs,
        'actualites': actualites,
    })


# ── Trains CRUD ───────────────────────────────────────────────

@user_passes_test(is_admin, login_url='login')
def add_train(request):
    form = TrainForm(request.POST or None)
    if form.is_valid():
        form.save()
        messages.success(request, "Métro ajouté avec succès.")
        return redirect('admin_custom')
    return render(request, 'gestion_trains/form_train.html', {'form': form, 'titre': 'Ajouter un Métro'})


@user_passes_test(is_admin, login_url='login')
def edit_train(request, pk):
    train = get_object_or_404(Train, pk=pk)
    form = TrainForm(request.POST or None, instance=train)
    if form.is_valid():
        form.save()
        messages.success(request, "Métro mis à jour.")
        return redirect('admin_custom')
    return render(request, 'gestion_trains/form_train.html', {'form': form, 'titre': 'Modifier le Métro'})


@user_passes_test(is_admin, login_url='login')
def delete_train(request, pk):
    get_object_or_404(Train, pk=pk).delete()
    messages.success(request, "Métro supprimé.")
    return redirect('admin_custom')


# ── Chauffeurs CRUD ───────────────────────────────────────────

@user_passes_test(is_admin, login_url='login')
def add_chauffeur(request):
    form = ChauffeurForm(request.POST or None)
    if form.is_valid():
        form.save()
        messages.success(request, "Chauffeur ajouté.")
        return redirect('admin_custom')
    return render(request, 'gestion_trains/form_chauffeur.html', {'form': form, 'titre': 'Ajouter un Chauffeur'})


@user_passes_test(is_admin, login_url='login')
def edit_chauffeur(request, pk):
    chauffeur = get_object_or_404(Chauffeur, pk=pk)
    form = ChauffeurForm(request.POST or None, instance=chauffeur)
    if form.is_valid():
        form.save()
        messages.success(request, "Chauffeur mis à jour.")
        return redirect('admin_custom')
    return render(request, 'gestion_trains/form_chauffeur.html', {'form': form, 'titre': 'Modifier le Chauffeur'})


@user_passes_test(is_admin, login_url='login')
def delete_chauffeur(request, pk):
    get_object_or_404(Chauffeur, pk=pk).delete()
    messages.success(request, "Chauffeur supprimé.")
    return redirect('admin_custom')


# ── Actualités CRUD ───────────────────────────────────────────

@user_passes_test(is_admin, login_url='login')
def add_actualite(request):
    form = ActualiteForm(request.POST or None)
    if form.is_valid():
        form.save()
        messages.success(request, "Actualité publiée.")
        return redirect('admin_custom')
    return render(request, 'gestion_trains/form_actualite.html', {'form': form, 'titre': 'Nouvelle Actualité'})


@user_passes_test(is_admin, login_url='login')
def edit_actualite(request, pk):
    actu = get_object_or_404(Actualite, pk=pk)
    form = ActualiteForm(request.POST or None, instance=actu)
    if form.is_valid():
        form.save()
        messages.success(request, "Actualité mise à jour.")
        return redirect('admin_custom')
    return render(request, 'gestion_trains/form_actualite.html', {'form': form, 'titre': "Modifier l'Actualité"})


@user_passes_test(is_admin, login_url='login')
def delete_actualite(request, pk):
    get_object_or_404(Actualite, pk=pk).delete()
    messages.success(request, "Actualité supprimée.")
    return redirect('admin_custom')


# ── Utilisateurs ──────────────────────────────────────────────

@user_passes_test(is_admin, login_url='login')
def toggle_user_status(request, pk):
    user = get_object_or_404(User, pk=pk)
    if user != request.user:
        user.is_active = not user.is_active
        user.save()
        messages.success(request, f"Compte {'activé' if user.is_active else 'désactivé'}.")
    return redirect('admin_custom')


@user_passes_test(is_admin, login_url='login')
def delete_user(request, pk):
    user = get_object_or_404(User, pk=pk)
    if user != request.user:
        user.delete()
        messages.success(request, "Utilisateur supprimé.")
    return redirect('admin_custom')