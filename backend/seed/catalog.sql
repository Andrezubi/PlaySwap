USE SwapPlayDB;

-- =========================================
-- CONSOLES (ids 1-6)
-- =========================================
INSERT INTO Console (Id, Name, Manufacturer, Generation, Description, Picture, ReleaseYear) VALUES
(1, 'PlayStation 5',      'Sony',      '9th', 'Sony''s ninth-generation home console with an ultra-fast SSD and DualSense controller.', 'playstation-5',      2020),
(2, 'PlayStation 4',      'Sony',      '8th', 'Sony''s eighth-generation home console.',                                   'playstation-4',      2013),
(3, 'Xbox Series X|S',    'Microsoft', '9th', 'Microsoft''s ninth-generation consoles, in Series X and Series S models.', 'xbox-series-x-s',    2020),
(4, 'Xbox One',           'Microsoft', '8th', 'Microsoft''s eighth-generation home console.',                             'xbox-one',           2013),
(5, 'Nintendo Switch',    'Nintendo',  '8th', 'Hybrid console that works both docked and handheld.',                      'nintendo-switch',    2017),
(6, 'Nintendo Switch 2',  'Nintendo',  '9th', 'Successor to the Nintendo Switch with backward compatibility.',            'nintendo-switch-2',  2025)
ON DUPLICATE KEY UPDATE
    Name = VALUES(Name),
    Manufacturer = VALUES(Manufacturer),
    Generation = VALUES(Generation),
    Description = VALUES(Description),
    Picture = VALUES(Picture),
    ReleaseYear = VALUES(ReleaseYear);

-- =========================================
-- GAMES (ids 1-19)
-- =========================================
INSERT INTO Game (Id, Name, Description, Picture, ReleaseDate, Publisher, Developer, AgeRating, MaxPlayers, IsMultiplayer) VALUES
(1,  'God of War Ragnarok',                     'Kratos and Atreus journey across the Nine Realms as Ragnarök approaches in this Norse mythology action-adventure.', 'god-of-war-ragnarok', '2022-11-09', 'Sony Interactive Entertainment', 'Santa Monica Studio', 'M', 1, FALSE),
(2,  'Elden Ring',                              'Open-world action RPG set in the Lands Between, created by FromSoftware with worldbuilding by George R. R. Martin.', 'elden-ring', '2022-02-25', 'Bandai Namco Entertainment', 'FromSoftware', 'M', 4, TRUE),
(3,  'The Legend of Zelda: Breath of the Wild', 'Open-world adventure set in a vast, ruined Hyrule.',                      'zelda-breath-of-the-wild',  '2017-03-03', 'Nintendo',                     'Nintendo EPD',                      'E10+', 1,  FALSE),
(4,  'Super Mario Odyssey',                     '3D platformer where Mario travels across kingdoms with Cappy.',           'super-mario-odyssey',       '2017-10-27', 'Nintendo',                     'Nintendo EPD',                      'E10+', 2,  TRUE),
(5,  'Mario Kart 8 Deluxe',                     'Kart racing with items, tracks and local and online multiplayer.',        'mario-kart-8-deluxe',       '2017-04-28', 'Nintendo',                     'Nintendo EPD',                      'E',    12, TRUE),
(6,  'Pokémon Legends: Arceus',                 'Action-RPG exploring the ancient Hisui region.',                          'pokemon-legends-arceus',    '2022-01-28', 'Nintendo / The Pokémon Company','Game Freak',                       'E10+', 1,  FALSE),
(7,  'Halo Infinite',                           'Sci-fi first-person shooter with campaign and free multiplayer.',         'halo-infinite',             '2021-12-08', 'Xbox Game Studios',            '343 Industries',                    'M',    24, TRUE),
(8,  'Forza Horizon 5',                         'Open-world racing festival set in Mexico.',                               'forza-horizon-5',           '2021-11-09', 'Xbox Game Studios',            'Playground Games',                  'E',    12, TRUE),
(9,  'The Last of Us Part II',                  'Post-apocalyptic action-adventure focused on revenge and its cost.',      'the-last-of-us-part-ii',    '2020-06-19', 'Sony Interactive Entertainment','Naughty Dog',                      'M',    1,  FALSE),
(10, 'Marvel''s Spider-Man: Miles Morales',     'Superhero adventure starring Miles Morales in winter New York.',          'spider-man-miles-morales',  '2020-11-12', 'Sony Interactive Entertainment','Insomniac Games',                  'T',    1,  FALSE),
(11, 'Horizon Forbidden West',                  'Open-world action RPG where Aloy faces new machines in the Western US.',  'horizon-forbidden-west',    '2022-02-18', 'Sony Interactive Entertainment','Guerrilla Games',                  'T',    1,  FALSE),
(12, 'Grand Theft Auto V',                      'Open-world crime game with three protagonists and GTA Online.',           'grand-theft-auto-v',        '2013-09-17', 'Rockstar Games',               'Rockstar North',                    'M',    30, TRUE),
(13, 'Red Dead Redemption 2',                   'Western epic following outlaw Arthur Morgan.',                            'red-dead-redemption-2',     '2018-10-26', 'Rockstar Games',               'Rockstar Games',                    'M',    32, TRUE),
(14, 'EA Sports FC 24',                         'Football simulation with licensed leagues, clubs and players.',           'ea-sports-fc-24',           '2023-09-29', 'Electronic Arts',              'EA Vancouver / EA Romania',         'E',    22, TRUE),
(15, 'Minecraft',                               'Sandbox game about building, mining and surviving.',                      'minecraft',                 '2011-11-18', 'Mojang Studios',               'Mojang Studios',                    'E10+', 8,  TRUE),
(16, 'Super Smash Bros. Ultimate',              'Crossover fighting game featuring characters from many franchises.',      'super-smash-bros-ultimate', '2018-12-07', 'Nintendo',                     'Bandai Namco Studios / Sora Ltd.',  'E10+', 8,  TRUE),
(17, 'Animal Crossing: New Horizons',           'Life simulation where you build a community on a deserted island.',       'animal-crossing-new-horizons','2020-03-20','Nintendo',                    'Nintendo EPD',                      'E',    8,  TRUE),
(18, 'Hollow Knight',                           'Hand-drawn metroidvania set in the insect kingdom of Hallownest.',        'hollow-knight',             '2017-02-24', 'Team Cherry',                  'Team Cherry',                       'E10+', 1,  FALSE),
(19, 'Gran Turismo 7',                          'Driving simulator with a huge car roster and online racing.',             'gran-turismo-7',            '2022-03-04', 'Sony Interactive Entertainment','Polyphony Digital',                'E',    NULL, TRUE)
ON DUPLICATE KEY UPDATE
    Name = VALUES(Name),
    Description = VALUES(Description),
    Picture = VALUES(Picture),
    ReleaseDate = VALUES(ReleaseDate),
    Publisher = VALUES(Publisher),
    Developer = VALUES(Developer),
    AgeRating = VALUES(AgeRating),
    MaxPlayers = VALUES(MaxPlayers),
    IsMultiplayer = VALUES(IsMultiplayer);

-- =========================================
-- GAME CONSOLE COMPATIBILITY
-- =========================================
INSERT IGNORE INTO GameConsoleCompatibility (GameId, ConsoleId, CompatibilityType, Notes) VALUES
-- God of War Ragnarök (1) and Elden Ring (2)
(1, 1, 'Native',   NULL),
(1, 2, 'Native',   'PS4 version available.'),
(2, 1, 'Native',   NULL),
(2, 2, 'Native',   NULL),
(2, 3, 'Native',   NULL),
(2, 4, 'Native',   NULL),

-- Nintendo first-party (Switch games playable on Switch 2)
(3,  5, 'Native',   NULL),
(3,  6, 'Backward', 'Playable on Switch 2 via backward compatibility.'),
(4,  5, 'Native',   NULL),
(4,  6, 'Backward', 'Playable on Switch 2 via backward compatibility.'),
(5,  5, 'Native',   NULL),
(5,  6, 'Backward', 'Playable on Switch 2 via backward compatibility.'),
(6,  5, 'Native',   NULL),
(6,  6, 'Backward', 'Playable on Switch 2 via backward compatibility.'),
(16, 5, 'Native',   NULL),
(16, 6, 'Backward', 'Playable on Switch 2 via backward compatibility.'),
(17, 5, 'Native',   NULL),
(17, 6, 'Backward', 'Playable on Switch 2 via backward compatibility.'),

-- Xbox first-party
(7, 3, 'Native', NULL),
(7, 4, 'Native', NULL),
(8, 3, 'Native', NULL),
(8, 4, 'Native', NULL),

-- PlayStation first-party
(9,  2, 'Native',   NULL),
(9,  1, 'Backward', 'PS4 version playable on PS5.'),
(10, 1, 'Native',   NULL),
(10, 2, 'Native',   NULL),
(11, 1, 'Native',   NULL),
(11, 2, 'Native',   NULL),
(19, 1, 'Native',   NULL),
(19, 2, 'Native',   NULL),

-- Rockstar
(12, 1, 'Native',   'Enhanced & Expanded edition.'),
(12, 2, 'Native',   NULL),
(12, 3, 'Native',   'Enhanced & Expanded edition.'),
(12, 4, 'Native',   NULL),
(13, 2, 'Native',   NULL),
(13, 4, 'Native',   NULL),
(13, 1, 'Backward', 'PS4 version playable on PS5.'),
(13, 3, 'Backward', 'Xbox One version playable on Series X|S.'),

-- Multi-platform
(14, 1, 'Native', NULL),
(14, 2, 'Native', NULL),
(14, 3, 'Native', NULL),
(14, 4, 'Native', NULL),
(14, 5, 'Native', 'Legacy edition.'),
(15, 1, 'Native', NULL),
(15, 2, 'Native', NULL),
(15, 3, 'Native', NULL),
(15, 4, 'Native', NULL),
(15, 5, 'Native', NULL),
(15, 6, 'Backward', 'Playable on Switch 2 via backward compatibility.'),
(18, 5, 'Native',   NULL),
(18, 2, 'Native',   NULL),
(18, 4, 'Native',   NULL),
(18, 1, 'Backward', 'PS4 version playable on PS5.'),
(18, 3, 'Backward', 'Xbox One version playable on Series X|S.'),
(18, 6, 'Backward', 'Playable on Switch 2 via backward compatibility.');
