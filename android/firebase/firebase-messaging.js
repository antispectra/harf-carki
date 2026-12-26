// Uygulama içi: bildirim kaydı Android'in kendi bildirim sisteminden gelir
export const isSupported = async () => !!window.YEREL.durum.push;
export const getMessaging = () => ({});
export const getToken = () => window.YEREL.cagir('pushAl');
export const deleteToken = () => window.YEREL.cagir('pushSil');
