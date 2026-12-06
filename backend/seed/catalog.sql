USE SwapPlayDB;
INSERT INTO Console (Id, Name, Manufacturer) VALUES (1, 'PlayStation 5', 'Sony');
INSERT INTO Game (Id, Name) VALUES (1, 'God of War Ragnarok'), (2, 'Elden Ring');
INSERT INTO GameConsoleCompatibility (GameId, ConsoleId) VALUES (1, 1), (2, 1);
