-- V16 ya se aplicó: la pista de la carta al alcalde no pedía conectores, como el resto del ciclo V
UPDATE reto_escritura
SET pista = 'Usa un saludo formal (Señor alcalde:), explica el problema, da dos razones y despídete con respeto (Atentamente). Usa además, por eso. Revisa las tildes.'
WHERE ciclo = 5 AND tipo = 'carta_formal' AND consigna LIKE 'Escribe una carta formal al alcalde%';
