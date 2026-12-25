export function getDoctorAvatar(doctor) {
  const prefix = (doctor?.tokenPrefix || '').toUpperCase();
  if (prefix === 'B') return '/images/dr-priya.svg';
  if (prefix === 'C') return '/images/dr-rohan.svg';
  return '/images/dr-aarav.svg';
}
