-- V9: primera fotografía real con licencia libre y registro de fotografías pendientes de permiso.
-- Fotografía: Wikimedia Commons, «Plaza Mayor de El Molar.jpg», Dirección General de Turismo de la Comunidad de Madrid,
-- CC BY 3.0 ES, tomada el 2002-07-11. Muestra el rótulo del Mesón Elcano bajo los soportales; se etiqueta como foto de archivo.
-- SHA-1 del original verificado contra Commons: c785a20ca8d30ca71cdd9cf0f5c69a926ae2f200.

INSERT INTO imagen_comercio (comercio_id, url, texto_alternativo, orden, fuente_url, sitio_fuente, autor, licencia, estado_permiso,
    requisitos_atribucion, fecha_verificacion, checksum_sha256, muestra_establecimiento)
SELECT c.id, '/images/comercios/meson-elcano-plaza-mayor-2002-1280.webp',
    'Soportales de la Plaza Mayor de El Molar con el rótulo del Mesón Elcano, en una fotografía de archivo de 2002', 0,
    'https://commons.wikimedia.org/wiki/File:Plaza_Mayor_de_El_Molar.jpg', 'Wikimedia Commons',
    'Dirección General de Turismo. Comunidad de Madrid', 'CC BY 3.0 ES', 'LICENCIA_LIBRE',
    'Citar autor y licencia CC BY 3.0 ES con enlace; indicar que la imagen se ha redimensionado y convertido a WebP.',
    DATE '2026-12-10', 'dcd5f7dee49330df1b7205e10d7bba9a24ee32ab6c40b26f4bdb68b8a3b6fcc7', TRUE
FROM comercio c JOIN municipio m ON m.id = c.municipio_id
WHERE m.slug = 'el-molar' AND c.slug = 'meson-elcano'
  AND NOT EXISTS (SELECT 1 FROM imagen_comercio i WHERE i.comercio_id = c.id AND i.url = '/images/comercios/meson-elcano-plaza-mayor-2002-1280.webp');

-- Candidatas pendientes: fuente localizada, sin permiso de reutilización. No se publican.
INSERT INTO candidato_imagen (comercio_id, fuente_url, sitio_fuente, autor, licencia_observada, nota, fecha_revision)
SELECT c.id, v.url, v.sitio, v.autor, v.licencia, v.nota, DATE '2026-12-10'
FROM (VALUES
    ('aerenisa-salon-de-belleza', 'https://www.aerenisa.es/', 'aerenisa.es', 'Sebas Calle (según metadatos de las fotos)', '© todos los derechos reservados', 'Fotos profesionales del salón en su web oficial. Pedir autorización al salón y al fotógrafo.'),
    ('peluqueria-roxy', 'https://peluqueria-roxy7.webnode.es/', 'peluqueria-roxy7.webnode.es', NULL, 'Sin licencia declarada (derechos reservados)', 'Fotos del local en su web oficial. Pedir autorización a la titular.'),
    ('bm-urban-el-molar', 'https://www.bmsupermercados.es/tienda-14290.htm', 'bmsupermercados.es', 'BM Supermercados', 'Web corporativa sin licencia de reutilización', 'Prioridad SEO máxima. Pedir foto de fachada a la tienda o hacerla con permiso.'),
    ('supermercado-dia-el-molar', 'https://www.dia.es/tiendas/buscador-tiendas/madrid/molar-el/28710/9032', 'dia.es', 'DIA', 'Web corporativa sin licencia de reutilización', 'Pedir autorización a la franquicia.'),
    ('restaurante-el-puntito', 'https://www.facebook.com/El-Puntito-245414668949295', 'facebook.com', NULL, 'Red social: sin licencia de reutilización', 'Prioridad SEO. Perfil de Facebook citado por el directorio municipal; pedir fotos al restaurante.'),
    ('hostal-azul', 'https://www.hostalazul.es', 'hostalazul.es', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('hostal-landhaus', 'https://www.hostallandhaus.es', 'hostallandhaus.es', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('la-posada-de-lola', 'https://www.posadadelola.com', 'posadadelola.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('academy-centro-de-ensenanza', 'https://www.centroacademy.com/', 'centroacademy.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('autoescuela-el-chaparral', 'https://autoescuelachaparral.es/', 'autoescuelachaparral.es', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('escuela-infantil-con-tus-manitas', 'https://www.escuelainfantilcontusmanitas.com', 'escuelainfantilcontusmanitas.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('escuela-infantil-santa-cecilia', 'https://escuelainfantil-santacecilia.com', 'escuelainfantil-santacecilia.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('cerrajeria-onoro', 'https://www.cerrajeriaonoro.com/', 'cerrajeriaonoro.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('los-castanos-jardineria', 'https://jardineria-loscastanos.com', 'jardineria-loscastanos.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('mafer', 'https://www.mafermat.es', 'mafermat.es', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('pinturas-isaval', 'https://www.isaval.es/tiendas/isaval-el-molar', 'isaval.es', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('piscina-y-spa', 'https://www.piscinayspa.com/es/', 'piscinayspa.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('proner-electricidad', 'https://pronerelectricidad.com/', 'pronerelectricidad.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('pvc-el-molar', 'https://pvcmolar.es', 'pvcmolar.es', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('svm-materiales', 'https://www.svmmateriales.com', 'svmmateriales.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('tecventana', 'https://www.tecventana.com', 'tecventana.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('atika-inversiones-inmobiliaria', 'https://www.atikainversiones.com', 'atikainversiones.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('centro-clinico-veterinario-soraya-sebastian', 'https://veterinariasorayasebastian.com', 'veterinariasorayasebastian.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('durcan-montelua-escuela-de-adiestramiento', 'https://www.durcanmontelua.com/', 'durcanmontelua.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('residencia-canina-jasmi', 'https://www.jasmi.es/', 'jasmi.es', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('cristalbox-el-molar', 'https://www.cristalbox.es/', 'cristalbox.es', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('estacion-de-servicio-repsol-a-1-km-41', 'https://www.repsol.es/buscador-eess-y-puntos-de-recarga/madrid/molar-el/a-1-41/', 'repsol.es', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('estacion-de-servicio-repsol-n-i-km-40-2', 'https://www.repsol.es/buscador-eess-y-puntos-de-recarga/madrid/molar-el/cr-n-1-402/', 'repsol.es', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('lazaro-martin-toyota', 'https://lazaromartin.toyota.es/', 'lazaromartin.toyota.es', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('motos-cars', 'https://www.motos-cars.com', 'motos-cars.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('power-regeneration', 'https://powerregeneration.es/', 'powerregeneration.es', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('talleres-m-sato', 'https://www.msato.es', 'msato.es', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('centro-hipico-la-dehesilla', 'https://fincaladehesillamadrid.com', 'fincaladehesillamadrid.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('escuela-de-vuelo-en-ultraligeros', 'https://www.aterriza.org/loring-el-molar-esc/', 'aterriza.org', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('granja-escuela-once-olivos', 'https://www.granjaescuelaonceolivos.com', 'granjaescuelaonceolivos.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('molar-gym', 'https://www.molargym.es', 'molargym.es', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('trqm-rutas-en-quad-y-buggy-madrid', 'https://www.rutasenquadmadrid.com', 'rutasenquadmadrid.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('bodega-el-espada', 'https://www.restaurantebodegaelespada.com', 'restaurantebodegaelespada.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('bodega-el-matador', 'https://www.bodegaselmatador.com', 'bodegaselmatador.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('cafe-plaza', 'https://cafeplaza.eatbu.com/', 'cafeplaza.eatbu.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('el-patio-de-los-olivos', 'https://www.elpatiodelosolivos.es', 'elpatiodelosolivos.es', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('finca-monteviejo', 'https://www.fincamonteviejo.com/', 'fincamonteviejo.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('la-bodega-del-picoteo', 'https://la-bodega-del-picoteo.ueniweb.com/', 'la-bodega-del-picoteo.ueniweb.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('la-cueva-de-krusty', 'https://la-cueva-de-krusty.eatbu.com/', 'la-cueva-de-krusty.eatbu.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('la-cueva-del-lobo', 'https://www.lacuevadelobo.com', 'lacuevadelobo.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('normandie-ondarreta', 'https://ondarreta.es', 'ondarreta.es', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('pizzeria-toscana', 'https://pizzatoscana.es/', 'pizzatoscana.es', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('centro-psicotecnico-coq-el-molar', 'https://www.certificados-medicos.com/el-molar/', 'certificados-medicos.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('farmacia-el-molar', 'https://www.farmaciaelmolar.com/', 'farmaciaelmolar.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('molardent', 'https://www.molardent.eu/', 'molardent.eu', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('residencia-isla-de-kos', 'https://isladekos.com/', 'isladekos.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('coprent', 'https://www.coprent.es/', 'coprent.es', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('gonerstudio-creative-agency', 'https://gonerstudio.com/', 'gonerstudio.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('mapfre-el-molar', 'https://www.mapfre.es/oficina/es_ES/el-molar/L6500/', 'mapfre.es', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('taxis-norte', 'https://www.taxisnorte.com/es', 'taxisnorte.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('viajes-zafiro-tours', 'https://booking.elmolar.zafirotours.es/', 'booking.elmolar.zafirotours.es', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('herbolario-la-vid', 'https://www.herbolariolavid.com', 'herbolariolavid.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.'),
    ('tinta-castiza', 'https://tintacastiza.com', 'tintacastiza.com', NULL, 'Sin licencia de reutilización comprobada', 'Revisar si la web oficial tiene fotos del local y pedir autorización al titular.')
) AS v(slug, url, sitio, autor, licencia, nota)
JOIN comercio c ON c.slug = v.slug
JOIN municipio m ON m.id = c.municipio_id AND m.slug = 'el-molar'
ON CONFLICT (comercio_id, fuente_url) DO NOTHING;
