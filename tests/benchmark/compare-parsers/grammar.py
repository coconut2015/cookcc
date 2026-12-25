#
# The SQL grammar for the LALR(1) tools: CookCC, CUP, Bison and BYACC/J.  gen.py
# writes it in the format of each one.  ANTLR, JavaCC and the handwritten parser
# need another form of it, in SqlParser.g4.in, SqlParser.jj.in and
# Handwritten.java.in.
#
# After => is the Java code for the value of the rule.  A rule without it has
# the value of its first symbol, or none if it is empty.

TOKENS = '''
    access add all alter and any as asc avg begin between bigint boolean by cascade case cast check coalesce
    column commit constraint count create cross current database date decimal default delete desc distinct drop else
    end except exists explain false first for foreign from full function grant group having in index inner insert
    integer intersect into is join key last left like limit max min natural not null nulls numeric offset on or order
    outer partition primary real references returning right rollback row rows select sequence set smallint sum table
    temporary text then time timestamp transaction trigger true truncate union unique update using values varchar view
    when where with
'''.split ()

PUNCTUATION = [('LP', '('), ('RP', ')'), ('COMMA', ','), ('SEMI', ';'), ('DOT', '.'), ('STAR', '*'), ('PLUS', '+'),
               ('MINUS', '-'), ('SLASH', '/'), ('PERCENT', '%'), ('EQ', '='), ('LT', '<'), ('GT', '>'), ('LE', '<='),
               ('GE', '>='), ('NE', '<>'), ('CONCAT', '||')]

# the tokens with a text
VALUES = ['ID', 'INT', 'DEC', 'STR']

# from the lowest precedence to the highest
PRECEDENCE = [('left', 'OR'), ('left', 'AND'), ('right', 'NOT'), ('left', 'PLUS MINUS CONCAT'),
              ('left', 'STAR SLASH PERCENT'), ('right', 'UMINUS')]

RULES = '''
script:
script: script statement SEMI                        => Tree.statement ($2)

statement: query
statement: insert
statement: update
statement: delete
statement: create

query: union opt_order opt_limit                     => Tree.node (Tree.QUERY, null, $1, $2, $3)
union: select
union: union UNION opt_all select                    => Tree.node (Tree.UNION, null, $1, $3, $4)
opt_all:
opt_all: ALL                                         => Tree.node (Tree.ALL, null)
select: SELECT opt_distinct items opt_from opt_where opt_group opt_having => Tree.node (Tree.SELECT, null, $2, $3, $4, $5, $6, $7)
opt_distinct:
opt_distinct: DISTINCT                               => Tree.node (Tree.DISTINCT, null)

items: item                                          => Tree.list ($1)
items: items COMMA item                              => Tree.add ($1, $3)
item: STAR                                           => Tree.node (Tree.STAR, null)
item: ID DOT STAR                                    => Tree.node (Tree.STAR, $1)
item: expr opt_alias                                 => Tree.node (Tree.ITEM, null, $1, $2)
opt_alias:
opt_alias: AS ID                                     => Tree.node (Tree.ID, $2)
opt_alias: ID                                        => Tree.node (Tree.ID, $1)

opt_from:
opt_from: FROM tables                                => $2
tables: joined                                       => Tree.list ($1)
tables: tables COMMA joined                          => Tree.add ($1, $3)
joined: source
joined: joined join source ON expr                   => Tree.node (Tree.JOIN, null, $1, $2, $3, $5)
join: JOIN                                           => Tree.node (Tree.INNER, null)
join: INNER JOIN                                     => Tree.node (Tree.INNER, null)
join: LEFT opt_outer JOIN                            => Tree.node (Tree.LEFT, null)
join: RIGHT opt_outer JOIN                           => Tree.node (Tree.RIGHT, null)
opt_outer:
opt_outer: OUTER                                     => null
source: ID opt_alias                                 => Tree.node (Tree.TABLE, $1, $2)
source: LP query RP opt_alias                        => Tree.node (Tree.SUBQUERY, null, $2, $4)

opt_where:
opt_where: WHERE expr                                => $2
opt_group:
opt_group: GROUP BY exprs                            => $3
opt_having:
opt_having: HAVING expr                              => $2
opt_order:
opt_order: ORDER BY orders                           => $3
orders: order                                        => Tree.list ($1)
orders: orders COMMA order                           => Tree.add ($1, $3)
order: expr                                          => Tree.node (Tree.ASC, null, $1)
order: expr ASC                                      => Tree.node (Tree.ASC, null, $1)
order: expr DESC                                     => Tree.node (Tree.DESC, null, $1)
opt_limit:
opt_limit: LIMIT INT                                 => Tree.node (Tree.LIMIT, $2)
opt_limit: LIMIT INT OFFSET INT                      => Tree.node (Tree.LIMIT, $2, Tree.node (Tree.INT, $4))

insert: INSERT INTO ID opt_names VALUES rows         => Tree.node (Tree.INSERT, $3, $4, $6)
insert: INSERT INTO ID opt_names query               => Tree.node (Tree.INSERT, $3, $4, $5)
opt_names:
opt_names: LP names RP                               => $2
names: ID                                            => Tree.list (Tree.node (Tree.ID, $1))
names: names COMMA ID                                => Tree.add ($1, Tree.node (Tree.ID, $3))
rows: row                                            => Tree.list ($1)
rows: rows COMMA row                                 => Tree.add ($1, $3)
row: LP exprs RP                                     => $2
update: UPDATE ID SET assigns opt_where              => Tree.node (Tree.UPDATE, $2, $4, $5)
assigns: assign                                      => Tree.list ($1)
assigns: assigns COMMA assign                        => Tree.add ($1, $3)
assign: ID EQ expr                                   => Tree.node (Tree.ASSIGN, $1, $3)
delete: DELETE FROM ID opt_where                     => Tree.node (Tree.DELETE, $3, $4)

create: CREATE TABLE ID LP columns RP                => Tree.node (Tree.CREATE, $3, $5)
columns: column                                      => Tree.list ($1)
columns: columns COMMA column                        => Tree.add ($1, $3)
column: ID type constraints                          => Tree.node (Tree.COLUMN, $1, $2, $3)
type: INTEGER                                        => Tree.node (Tree.TYPE, "integer")
type: BIGINT                                         => Tree.node (Tree.TYPE, "bigint")
type: BOOLEAN                                        => Tree.node (Tree.TYPE, "boolean")
type: TEXT                                           => Tree.node (Tree.TYPE, "text")
type: DATE                                           => Tree.node (Tree.TYPE, "date")
type: TIMESTAMP                                      => Tree.node (Tree.TYPE, "timestamp")
type: VARCHAR LP INT RP                              => Tree.node (Tree.TYPE, "varchar", Tree.node (Tree.INT, $3))
type: DECIMAL LP INT COMMA INT RP                    => Tree.node (Tree.TYPE, "decimal", Tree.node (Tree.INT, $3), Tree.node (Tree.INT, $5))
constraints:
constraints: constraints constraint                  => Tree.add ($1, $2)
constraint: NULL                                     => Tree.node (Tree.NULL, null)
constraint: NOT NULL                                 => Tree.node (Tree.NOT, null)
constraint: UNIQUE                                   => Tree.node (Tree.UNIQUE, null)
constraint: PRIMARY KEY                              => Tree.node (Tree.PRIMARY, null)
constraint: DEFAULT_ primary                         => Tree.node (Tree.DEFAULT, null, $2)
constraint: REFERENCES ID LP ID RP                   => Tree.node (Tree.REFERENCES, $2, Tree.node (Tree.ID, $4))

exprs: expr                                          => Tree.list ($1)
exprs: exprs COMMA expr                              => Tree.add ($1, $3)
expr: expr OR expr                                   => Tree.node (Tree.OR, null, $1, $3)
expr: expr AND expr                                  => Tree.node (Tree.AND, null, $1, $3)
expr: NOT expr                                       => Tree.node (Tree.NOT, null, $2)
expr: predicate
predicate: sum
predicate: sum EQ sum                                => Tree.node (Tree.EQ, null, $1, $3)
predicate: sum NE sum                                => Tree.node (Tree.NE, null, $1, $3)
predicate: sum LT sum                                => Tree.node (Tree.LT, null, $1, $3)
predicate: sum GT sum                                => Tree.node (Tree.GT, null, $1, $3)
predicate: sum LE sum                                => Tree.node (Tree.LE, null, $1, $3)
predicate: sum GE sum                                => Tree.node (Tree.GE, null, $1, $3)
predicate: sum LIKE sum                              => Tree.node (Tree.LIKE, null, $1, $3)
predicate: sum NOT LIKE sum                          => Tree.not (Tree.node (Tree.LIKE, null, $1, $4))
predicate: sum BETWEEN sum AND sum                   => Tree.node (Tree.BETWEEN, null, $1, $3, $5)
predicate: sum NOT BETWEEN sum AND sum               => Tree.not (Tree.node (Tree.BETWEEN, null, $1, $4, $6))
predicate: sum IN LP exprs RP                        => Tree.node (Tree.IN, null, $1, $4)
predicate: sum NOT IN LP exprs RP                    => Tree.not (Tree.node (Tree.IN, null, $1, $5))
predicate: sum IN LP query RP                        => Tree.node (Tree.IN, null, $1, $4)
predicate: sum NOT IN LP query RP                    => Tree.not (Tree.node (Tree.IN, null, $1, $5))
predicate: sum IS NULL                               => Tree.node (Tree.IS_NULL, null, $1)
predicate: sum IS NOT NULL                           => Tree.not (Tree.node (Tree.IS_NULL, null, $1))
predicate: EXISTS LP query RP                        => Tree.node (Tree.EXISTS, null, $3)
sum: sum PLUS sum                                    => Tree.node (Tree.PLUS, null, $1, $3)
sum: sum MINUS sum                                   => Tree.node (Tree.MINUS, null, $1, $3)
sum: sum CONCAT sum                                  => Tree.node (Tree.CONCAT, null, $1, $3)
sum: sum STAR sum                                    => Tree.node (Tree.TIMES, null, $1, $3)
sum: sum SLASH sum                                   => Tree.node (Tree.DIVIDE, null, $1, $3)
sum: sum PERCENT sum                                 => Tree.node (Tree.MODULO, null, $1, $3)
sum: MINUS sum %prec UMINUS                          => Tree.node (Tree.NEGATE, null, $2)
sum: primary
primary: INT                                         => Tree.node (Tree.INT, $1)
primary: DEC                                         => Tree.node (Tree.DEC, $1)
primary: STR                                         => Tree.node (Tree.STR, $1)
primary: NULL                                        => Tree.node (Tree.NULL, null)
primary: TRUE                                        => Tree.node (Tree.TRUE, null)
primary: FALSE                                       => Tree.node (Tree.FALSE, null)
primary: ID                                          => Tree.node (Tree.ID, $1)
primary: ID DOT ID                                   => Tree.node (Tree.FIELD, $1, Tree.node (Tree.ID, $3))
primary: ID LP RP                                    => Tree.node (Tree.CALL, $1)
primary: ID LP exprs RP                              => Tree.node (Tree.CALL, $1, $3)
primary: COUNT LP STAR RP                            => Tree.node (Tree.COUNT, null)
primary: COUNT LP expr RP                            => Tree.node (Tree.COUNT, null, $3)
primary: CASE whens opt_else END                     => Tree.node (Tree.CASE, null, $2, $3)
primary: CAST LP expr AS type RP                     => Tree.node (Tree.CAST, null, $3, $5)
primary: LP expr RP                                  => $2
primary: LP query RP                                 => $2
whens: when                                          => Tree.list ($1)
whens: whens when                                    => Tree.add ($1, $2)
when: WHEN expr THEN expr                            => Tree.node (Tree.WHEN, null, $2, $4)
opt_else:
opt_else: ELSE expr                                  => $2
'''


def rules ():
    """Returns the left side, the symbols, the precedence token and the code of each rule."""
    result = []
    for line in RULES.strip ().splitlines ():
        if not line:
            continue
        line, _, code = line.partition ('=>')
        left, _, right = line.partition (':')
        right, _, precedence = right.partition ('%prec')
        result.append ((left, right.split (), precedence.strip (), code.strip ()))
    return result
