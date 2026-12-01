-- F2. Số phim và số vé theo thể loại
SELECT m.genre AS genre,
       COUNT(DISTINCT m.id) AS so_phim,
       COALESCE(SUM(CASE WHEN b.status = 'CONFIRMED' THEN b.quantity ELSE 0 END), 0) AS so_ve
FROM movies m
LEFT JOIN showtimes s ON s.movie_id = m.id
LEFT JOIN bookings b ON b.showtime_id = s.id AND b.status = 'CONFIRMED'
GROUP BY m.genre
ORDER BY so_ve DESC, genre ASC;