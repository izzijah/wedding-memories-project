export const WEDDING_CONFIG = {
  couple: 'Hafizah & Izryzza',
  shortCouple: '#IzzIjah',
  dateLabel: '12/12/2026',
  dateIso: '2026-12-12T11:00:00+08:00',
  dateEndIso: '2026-12-12T16:00:00+08:00',
  eventTitle: 'Majlis Perkahwinan Hafizah & Izryzza',
  timeLabel: '11:00 AM',
  rsvpDeadline: '05/12/2026',
  venue: '71, Kampung Chennah,',
  address: '71650 Jelebu, Negeri Sembilan',
  mapsUrl: 'https://goo.gl/maps/hNLXsb5qWYBrjJyc9?g_st=ac',
  wazeUrl: 'https://waze.com/ul/hw289ddrzb',
  musicUrl: 'assets/music/01.mp3',
  heroImage: 'assets/hero.jpg',
  tentative: [
    { time: '11:00 AM', activity: 'Ketibaan Tetamu' },
    { time: '12:30 PM', activity: 'Ketibaan Pengantin' },
    { time: '2:00 PM', activity: 'Sesi Bergambar' },
    { time: '4:00 PM', activity: 'Majlis Tamat' }
  ],
  contacts: [
    { name: 'Hazura', phone: '+60162209586' },
    { name: 'Haizam', phone: '+60133183138' },
    { name: 'Rauf', phone: '+60198577691' }
  ],
  gallery: [
    { src: 'assets/gallery/01.jpg', wide: true },
    { src: 'assets/gallery/02.jpg', wide: false },
    { src: 'assets/gallery/03.jpg', wide: false },
    { src: 'assets/gallery/04.jpg', wide: false },
    { src: 'assets/gallery/05.jpg', wide: false },
    { src: 'assets/gallery/06.jpg', wide: true }
  ]
} as const;
