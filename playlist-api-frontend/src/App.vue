<template>
  <div class="container">
    <h1>Grojaraščių Valdymas</h1>

    <div class="controls">
      <button class="btn-secondary" @click="fetchPlaylists">Atnaujinti sąrašą</button>
      <input type="text" v-model="spotifyId" placeholder="Įveskite Spotify ID...">
      <button @click="importPlaylist" :disabled="isImporting">
        {{isImporting ? 'Kraunama...' : 'Importuoti' }}
      </button>
    </div>

    <div v-if="isLoading" class="status-msg">Kraunami duomenys...</div>
    <div v-else-if="playlists.length === 0" class="status-msg">Grojaraščių nėra.</div>

    <div v-else class="playlist-card" v-for="p in playlists" :key="p.id">
      <div class="playlist-header">
        <img :src="p.imageUrl" class="playlist-img">
        <div class="playlist-details">
          <h3>{{p.name}}</h3>
          <p>{{p.description}}</p>
        </div>
        <div class="playlist-actions">
          <input type="number" v-model="p.rating" min="0" max="5" @change="ratePlaylist(p)">
          <button @click="p.showTracks = !p.showTracks">
            Dainos ({{p.tracks ? p.tracks.length : 0}})
          </button>
          <button class="btnDelete" @click="deletePlaylist(p.id)">Ištrinti</button>
        </div>
      </div>

      <div v-show="p.showTracks" class="track-list">
        <div class="track-item" v-for="t in p.tracks" :key="t.id">
          <span class="tOrder">{{t.trackOrder}}</span>
          <img :src="t.imageUrl" class="track-img" alt="Track">
          <div class="tName">
            <strong>{{t.songTitle}}</strong> — {{t.songArtist}}
          </div>
          <span class="tTime">{{formatTime(t.durationMs)}}</span>
          <a :href="t.youtubeUrl" target="_blank">
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 28.57 20" width="30" height="20"
                 preserveAspectRatio="xMidYMid meet">
              <g>
                <path
                    d="M27.9727 3.12324C27.6435 1.89323 26.6768 0.926623 25.4468 0.597366C23.2197 2.24288e-07 14.285 0 14.285 0C14.285 0 5.35042 2.24288e-07 3.12323 0.597366C1.89323 0.926623 0.926623 1.89323 0.597366 3.12324C2.24288e-07 5.35042 0 10 0 10C0 10 2.24288e-07 14.6496 0.597366 16.8768C0.926623 18.1068 1.89323 19.0734 3.12323 19.4026C5.35042 20 14.285 20 14.285 20C14.285 20 23.2197 20 25.4468 19.4026C26.6768 19.0734 27.6435 18.1068 27.9727 16.8768C28.5701 14.6496 28.5701 10 28.5701 10C28.5701 10 28.5677 5.35042 27.9727 3.12324Z"
                    fill="#FF0000"/>
                <path d="M11.4253 14.2854L18.8477 10.0004L11.4253 5.71533V14.2854Z" fill="white"/>
              </g>
            </svg>
          </a>
          <input type="number" v-model="t.personalRating" min="0" max="5" @change="rateTrack(t)">
          <button class="btnDelete btnSmall" @click="deleteTrack(t.id)">X</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import {onMounted, ref} from 'vue';

const API_URL = 'http://localhost:8997/api';

const playlists = ref([]);
const spotifyId = ref('');
const isLoading = ref(false);
const isImporting = ref(false);

async function fetchPlaylists() {
  isLoading.value = true;
  try {
    const response = await fetch(`${API_URL}/playlists`);
    if (!response.ok) throw new Error();
    let data = await response.json();
    playlists.value = data.map(p => ({...p, showTracks: false}));
  } catch (error) {
    console.error('Klaida kraunant grojaraščius.');
  } finally {
    isLoading.value = false;
  }
}

async function importPlaylist() {
  if (!spotifyId.value.trim()) return;
  isImporting.value = true;
  try {
    const response = await fetch(`${API_URL}/playlists/import/${spotifyId.value.trim()}`, {method: 'POST'});
    if (response.ok) {
      spotifyId.value = '';
      await fetchPlaylists();
    } else {
      alert('Nepavyko importuoti.');
    }
  } catch (error) {
    alert('Sistemos klaida.');
  } finally {
    isImporting.value = false;
  }
}

async function deletePlaylist(id) {
  if (!confirm('Ištrinti grojaraštį?')) return;
  const response = await fetch(`${API_URL}/playlists/${id}`, {method: 'DELETE'});
  if (response.ok || response.status === 204) playlists.value = playlists.value.filter(p => p.id !== id);
}

async function deleteTrack(trackId) {
  if (!confirm('Ištrinti dainą?')) return;
  const response = await fetch(`${API_URL}/tracks/${trackId}`, {method: 'DELETE'});
  if (response.ok || response.status === 204) await fetchPlaylists();
}

async function ratePlaylist(playlist) {
  await fetch(`${API_URL}/playlists/${playlist.id}/rate`, {
    method: 'PATCH',
    headers: {'Content-Type': 'application/json'},
    body: JSON.stringify({rating: parseInt(playlist.rating)})
  });
}

async function rateTrack(track) {
  await fetch(`${API_URL}/tracks/${track.id}/rate`, {
    method: 'PATCH',
    headers: {'Content-Type':'application/json'},
    body: JSON.stringify({rating: parseInt(track.personalRating)})
  });
}

function formatTime(ms) {
  let min = Math.floor(ms / 60000);
  let sec = ((ms % 60000) / 1000).toFixed(0);
  return min + ":" + (sec < 10 ? '0' : '') + sec;
}

onMounted(() => {
  fetchPlaylists();
});
</script>

<style>
body {
  font-family: 'Segoe UI', sans-serif;
  background-color: #f3f4f6;
  color: #333;
  margin: 0;
  padding: 20px
}

.container {
  max-width: 800px;
  margin: 0 auto;
}

h1 {
  text-align: center;
  color: #1db954;
}

.controls {
  display: flex;
  gap: 10px;
  margin-bottom: 20px;
  background: white;
  padding: 15px;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(81, 81, 81, 0.05);
}

.controls input {
  flex-grow: 1;
  padding: 10px;
  border: 1px solid #ffffff;
  border-radius: 6px;
}

button {
  padding: 10px 15px;
  border: 1px green;
  border-radius: 6px;
  background-color: #1db954;
  color: white;
  font-weight: bold;
  cursor: pointer;
  transition: 0.2s;
}

button:hover:not(:disabled) {
  background-color: #14833b;
}

button:disabled {
  background-color: #a1a0a0;
  cursor: not-allowed;
}

.btnDelete {
  background-color: #e74c3c;
}

.btnDelete:hover {
  background-color: #c0392b;
}

.btn-secondary {
  background-color: #4a5568;
}

.btn-secondary:hover {
  background-color: #2d3748;
}

.playlist-card {
  background: white;
  padding: 20px;
  border-radius: 8px;
  margin-bottom: 15px;
  box-shadow: 0 2px 4px rgba(64, 64, 64, 0.04);
}

.playlist-header {
  display: flex;
  align-items: center;
  gap: 15px;
  flex-wrap: wrap;
}

.playlist-img {
  width: 70px;
  height: 70px;
  border-radius: 6px
}

.playlist-details {
  flex-grow: 1;
}

.playlist-details h3 {
  color: #111
}

.playlist-details p {
  color: #666
}

.playlist-actions {
  display: flex;
  gap: 10px;
  align-items: center;
}

.track-list {
  margin-top: 15px;
  padding-top: 15px;
  border-top: 1px solid #edf2f7;
}

.track-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 10px;
  border-radius: 6px;
  font-size: 0.9em;
}

.track-item:hover {
  background-color: #f7fafc;
}

.track-img {
  width: 40px;
  height: 40px;
  border-radius: 4px;
  object-fit: cover;
}

.tOrder {
  color: #a0aec0;
  width: 20px;
  text-align: right;
}

.tName {
  flex-grow: 1;
}

.tTime {
  color: #a0aec0;
  font-size: 0.85em;
}

input[type="number"] {
  width: 45px;
  padding: 5px;
  border: 1px solid #ddd;
  border-radius: 4px;
  text-align: center;
}

.btnSmall {
  padding: 4px 8px;
  font-size: 0.8em;
}
</style>