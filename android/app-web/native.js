/* Flora Merge for Android: the game's window.FloraNative, backed by the app's Java bridge
   (window.FloraAndroid in MainActivity.java). It loads before the game, which reads it once.

   This is the closed-test build: there is no ads SDK and nothing is sold yet.
   - A Sun Boost needs no ad: it is given straight away, with the game's own cooldown and
     daily limit (the game shows "Free boost" because FLORA_BUILD.boosts is "free").
   - Purchases are off, so the VIP Action is bought with Eco-Gems only.
   Real rewarded ads (AdMob, with the EU consent form) replace showRewarded() in a later build. */
(function () {
  'use strict';
  var A = window.FloraAndroid || null;

  function call(name, arg) {
    try {
      if (!A || typeof A[name] !== 'function') return null;
      return arguments.length > 1 ? A[name](arg) : A[name]();
    } catch (e) {
      return null;
    }
  }

  window.FloraNative = {
    // Ads: none in this build.
    adsReady: function () { return true; },
    preloadAds: function () {},
    showRewarded: function () { return Promise.resolve({ ok: true }); },
    adsStatusText: function () { return 'Sun Boosts are free in this version.'; },
    adsStatusShort: function () { return 'Free'; },
    privacyOptionsRequired: function () { return false; },
    showPrivacyOptions: function () {},

    // Purchases: off.
    purchasesEnabled: function () { return false; },
    price: function () { return null; },
    canBuy: function () { return false; },
    buy: function () { return Promise.resolve({ ok: false, reason: 'unavailable' }); },
    storeStatusText: function () { return 'Nothing is sold in this version.'; },

    // The phone.
    haptic: function (kind) { call('haptic', String(kind || '')); },
    backup: function (json) { call('backup', String(json)); },
    restoreBackup: function () { return Promise.resolve(call('restoreBackup') || null); },
    clearBackup: function () { call('clearBackup'); },
    requestReview: function () {},
    appReady: function () { call('appReady'); }
  };
})();
