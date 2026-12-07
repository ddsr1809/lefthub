-- Las visitas al sitio vocesdeizquierda.com (hito 7), sin cookies.
--
-- Una fila por día, tipo y clave con su total; nada de quién visitó:
--   vistas       (clave vacía)  páginas abiertas
--   visitantes   (clave vacía)  personas distintas en el día
--   pagina       /novedades/, /creador/juan-perez, «otra»…
--   origen       google, facebook, whatsapp, «directo», «otro sitio», «campaña: …»
--   dispositivo  android, iphone, computadora, otro
--   idioma       es, en
--
-- La escribe solo visitas/ContadorDeVisitas, que suma cada minuto lo que
-- juntó en memoria y borra lo de más de 400 días. Los días van en la hora de
-- Hermosillo. Aditivo: la versión anterior del servidor no la toca.

create table visitas_del_sitio (
    dia    date    not null,
    tipo   text    not null,
    clave  text    not null default '',
    cuenta integer not null default 0,
    primary key (dia, tipo, clave)
);
