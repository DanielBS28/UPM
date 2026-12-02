SELECT ac.first_name , ac.last_name , COUNT(*) Total
FROM film_actor fiac
INNER JOIN actor ac
ON ac.actor_id = fiac.actor_id
WHERE ac.first_name = 'Lonzo' AND ac.last_name = 'Bode'
GROUP BY ac.first_name , ac.last_name ;


-- Para nombre y apellido
CREATE INDEX name_last_name
USING BTREE
ON actor (last_name, first_name);

DROP INDEX name_last_name ON actor;

-- para nombre solo 
CREATE INDEX solo_nombre
USING BTREE
ON actor (first_name);

DROP INDEX solo_nombre ON actor;

-- para apellido solo 
CREATE INDEX apellido
USING BTREE
ON actor (last_name);

DROP INDEX apellido ON actor;
