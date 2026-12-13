insert into team (name, acronym, budget) values ('OGC Nice', 'NIC', 120000000.00);
insert into team (name, acronym, budget) values ('Paris Saint-Germain', 'PSG', 850000000.00);
insert into team (name, acronym, budget) values ('AS Monaco', 'MON', 380000000.00);
insert into team (name, acronym, budget) values ('Olympique Lyonnais', 'LYO', 260000000.00);
insert into team (name, acronym, budget) values ('LOSC Lille', 'LIL', 180000000.00);
insert into team (name, acronym, budget) values ('Stade Rennais', 'REN', 150000000.00);
insert into team (name, acronym, budget) values ('RC Lens', 'LEN', 140000000.00);
insert into team (name, acronym, budget) values ('RC Strasbourg', 'STR', 110000000.00);
insert into team (name, acronym, budget) values ('FC Nantes', 'NAN', 90000000.00);
insert into team (name, acronym, budget) values ('Toulouse FC', 'TOU', 70000000.00);
insert into team (name, acronym, budget) values ('Stade Brestois', 'BRE', 60000000.00);
insert into team (name, acronym, budget) values ('FC Metz', 'MET', 45000000.00);

insert into player (name, position, team_id) select 'Lucas Martin', 'GK', id from team where acronym = 'NIC';
insert into player (name, position, team_id) select 'Hugo Bernard', 'DF', id from team where acronym = 'NIC';
insert into player (name, position, team_id) select 'Enzo Petit', 'MF', id from team where acronym = 'NIC';
insert into player (name, position, team_id) select 'Nathan Moreau', 'FW', id from team where acronym = 'NIC';

insert into player (name, position, team_id) select 'Theo Laurent', 'GK', id from team where acronym = 'PSG';
insert into player (name, position, team_id) select 'Malik Diallo', 'DF', id from team where acronym = 'PSG';
insert into player (name, position, team_id) select 'Antoine Girard', 'MF', id from team where acronym = 'PSG';
insert into player (name, position, team_id) select 'Ibrahim Traore', 'FW', id from team where acronym = 'PSG';

insert into player (name, position, team_id) select 'Paul Mercier', 'GK', id from team where acronym = 'MON';
insert into player (name, position, team_id) select 'Yanis Roche', 'DF', id from team where acronym = 'MON';
insert into player (name, position, team_id) select 'Marco Bianchi', 'MF', id from team where acronym = 'MON';

insert into player (name, position, team_id) select 'Remy Faure', 'GK', id from team where acronym = 'LYO';
insert into player (name, position, team_id) select 'Karim Benali', 'DF', id from team where acronym = 'LYO';
insert into player (name, position, team_id) select 'Julien Roy', 'FW', id from team where acronym = 'LYO';

insert into player (name, position, team_id) select 'Alexandre Colin', 'GK', id from team where acronym = 'LIL';
insert into player (name, position, team_id) select 'Mathis Leroy', 'MF', id from team where acronym = 'LIL';

insert into player (name, position, team_id) select 'Baptiste Simon', 'DF', id from team where acronym = 'REN';
insert into player (name, position, team_id) select 'Noah Fontaine', 'FW', id from team where acronym = 'REN';

insert into player (name, position, team_id) select 'Etienne Dubois', 'GK', id from team where acronym = 'LEN';
insert into player (name, position, team_id) select 'Sofiane Haddad', 'MF', id from team where acronym = 'LEN';

insert into player (name, position, team_id) select 'Victor Perrin', 'DF', id from team where acronym = 'STR';
insert into player (name, position, team_id) select 'Adrien Gauthier', 'DF', id from team where acronym = 'NAN';
insert into player (name, position, team_id) select 'Romain Blanchard', 'GK', id from team where acronym = 'TOU';
insert into player (name, position, team_id) select 'Maxime Chevalier', 'FW', id from team where acronym = 'BRE';
insert into player (name, position, team_id) select 'Louis Marchand', 'MF', id from team where acronym = 'MET';
