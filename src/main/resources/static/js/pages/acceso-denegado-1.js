
    (function(){
      const btn = document.getElementById('btnCloseDenied');

      function goBackSafe(){
        if (window.history.length > 1) {
          window.history.back();
        } else {
          window.location.href = '/inicio';
        }
      }

      btn && btn.addEventListener('click', goBackSafe);

      document.addEventListener('keydown', (e) => {
        if (e.key === 'Escape') goBackSafe();
      });
    })();
  