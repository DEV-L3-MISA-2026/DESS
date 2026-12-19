#!/usr/bin/env bash
# Template Université d'Antananarivo (modèle de test) + base fictive rejouable.
# Mode démo explicite seulement. Jamais en production par défaut.
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/../lib/env.sh"

usage() {
    cat <<EOF
Usage: $(basename "$0") --demo [--reset-demo] [--skip-migrate]

Installe le template de test Université d'Antananarivo dans
config/institution.xml (sauvegarde de l'ancien fichier), applique les
migrations, puis les seeds fictifs UA : facultés, mentions, parcours,
groupes, étudiants, professeurs, cours, examens et sessions cohérentes.
Rejouable sans doublons.

Gardes : --demo obligatoire, base nommée dess_uiux ou contenant demo,
dev ou test. Sauvegarde pg_dump avant écriture dans backups/.
Comptes démo : si DESS_DEMO_PASSWORD est défini dans l'environnement,
les comptes professeurs et admins de périmètre sont créés ou mis à jour
avec ce mot de passe haché. Sinon aucun compte n'est touché, utiliser
les scripts de réinitialisation en saisie cachée.
--reset-demo supprime seulement les lignes des seeds UA (ids 92xxxxx,
93xxxxx, groupes ua-, cours UE) après sauvegarde, puis réinstalle.
EOF
}

demo="false"; reset="false"; migrate="true"
while (( $# > 0 )); do
    case "$1" in
        --demo) demo="true" ;;
        --reset-demo) reset="true" ;;
        --skip-migrate) migrate="false" ;;
        -h|--help) usage; exit 0 ;;
        *) usage >&2; exit 64 ;;
    esac
    shift
done

if [[ "$demo" != "true" ]]; then
    echo "error: mode démo explicite requis, relancer avec --demo." >&2
    exit 64
fi

dess_load_env
dess_require_db_password

case "$DESS_DB_NAME" in
    dess_uiux|*demo*|*dev*|*test*) ;;
    *)
        echo "error: base '$DESS_DB_NAME' refusée, seed démo réservé aux bases dess_uiux, demo, dev ou test." >&2
        exit 1
        ;;
esac

if [[ "${DESS_ENV:-}" == "production" || "${DESS_ENV:-}" == "prod" ]]; then
    echo "error: DESS_ENV=production, seed démo refusé." >&2
    exit 1
fi

psql_cmd=(psql -h "$DESS_DB_HOST" -p "$DESS_DB_PORT" -U "$DESS_DB_USER"
          -d "$DESS_DB_NAME" -v ON_ERROR_STOP=1)
export PGPASSWORD="$DESS_DB_PASSWORD"

mkdir -p "$DESS_REPO_ROOT/backups"
stamp="$(date +%Y%m%d-%H%M%S)"
backup="$DESS_REPO_ROOT/backups/${DESS_DB_NAME}-before-ua-demo-${stamp}.sql"
echo "Sauvegarde avant seed démo : $backup"
pg_dump -h "$DESS_DB_HOST" -p "$DESS_DB_PORT" -U "$DESS_DB_USER" \
    -d "$DESS_DB_NAME" --no-owner --no-privileges > "$backup"

# Template institution de test, sauvegarde de la config existante.
template="$DESS_REPO_ROOT/dess-app/src/main/resources/examples/universite-antananarivo-test.xml"
mkdir -p "$DESS_REPO_ROOT/config"
if [[ -f "$DESS_REPO_ROOT/config/institution.xml" ]] \
   && ! cmp -s "$template" "$DESS_REPO_ROOT/config/institution.xml"; then
    cp "$DESS_REPO_ROOT/config/institution.xml" \
       "$DESS_REPO_ROOT/config/institution.xml.before-ua-demo-${stamp}"
    echo "Ancienne config institution sauvegardée."
fi
cp "$template" "$DESS_REPO_ROOT/config/institution.xml"
echo "Template installé : config/institution.xml (Université d'Antananarivo, modèle de test)"

if [[ "$migrate" == "true" ]]; then
    "$DESS_REPO_ROOT/ops/db/migrate.sh" migrate
fi

if [[ "$reset" == "true" ]]; then
    echo "Reset démo : suppression des seules lignes seed UA."
    "${psql_cmd[@]}" <<'SQL'
BEGIN;
DELETE FROM exam_session_request_candidate WHERE request_id IN
  (SELECT id FROM exam_session_request WHERE professor_person_id >= 9200000);
DELETE FROM exam_session_request_invigilator WHERE request_id IN
  (SELECT id FROM exam_session_request WHERE professor_person_id >= 9200000);
DELETE FROM exam_session_request WHERE professor_person_id >= 9200000;
DELETE FROM assessment WHERE id IN
  (SELECT md5('ua-assessment-' || code)::uuid FROM course WHERE code LIKE '%-UE1');
DELETE FROM course_offering_teacher WHERE teacher_person_id >= 9200000
  OR course_offering_id IN (SELECT id FROM course_offering WHERE academic_period_id = 9200001);
DELETE FROM course_offering_group WHERE course_offering_id IN
  (SELECT id FROM course_offering WHERE academic_period_id = 9200001);
DELETE FROM course_offering WHERE academic_period_id = 9200001;
DELETE FROM group_enrollment WHERE student_id >= 9200000;
DELETE FROM program_enrollment WHERE student_id >= 9200000;
DELETE FROM student WHERE id >= 9200000;
DELETE FROM teacher WHERE id >= 9200000;
DELETE FROM app_user WHERE id >= 9200000;
DELETE FROM student_group WHERE owning_unit_id LIKE 'ua-%' AND code NOT IN ('L1','L2');
DELETE FROM course WHERE code LIKE '%-UE1' OR code LIKE '%-UE2' OR code LIKE '%-UE3';
DELETE FROM program_version WHERE id >= 9200000;
DELETE FROM academic_program WHERE id >= 9200000;
DELETE FROM period WHERE id = 9200001;
COMMIT;
SQL
fi

"${psql_cmd[@]}" -f "$SCRIPT_DIR/seed-ua-gll1.sql"
"${psql_cmd[@]}" -f "$SCRIPT_DIR/seed-ua-students.sql"
# seed-ua-rest affirme les totaux d'une base neuve, on retire ce bloc
# pour rester rejouable sur une base démo qui contient déjà des données.
tmp_rest="$(mktemp)"
trap 'rm -f "$tmp_rest"' EXIT
python3 - "$SCRIPT_DIR/seed-ua-rest.sql" "$tmp_rest" <<'PY'
import pathlib, sys
text = pathlib.Path(sys.argv[1]).read_text()
start = text.find("DO $$")
end = text.find("END $$;")
if start >= 0 and end > start:
    text = text[:start] + text[end + len("END $$;"):]
pathlib.Path(sys.argv[2]).write_text(text)
PY
"${psql_cmd[@]}" -f "$tmp_rest"
"${psql_cmd[@]}" -f "$SCRIPT_DIR/seed-ua-demo.sql"

if [[ -n "${DESS_DEMO_PASSWORD:-}" ]]; then
    echo "Comptes démo : création ou mise à jour avec le mot de passe de l'environnement (haché)."
    python3 - <<'PY' | "${psql_cmd[@]}"
import base64, hashlib, os, secrets
password = os.environ["DESS_DEMO_PASSWORD"]
salt = secrets.token_bytes(16)
digest = hashlib.pbkdf2_hmac("sha256", password.encode(), salt, 600000, dklen=32)
encoded = "pbkdf2-sha256$600000$" + base64.b64encode(salt).decode() + "$" + base64.b64encode(digest).decode()
accounts = [
    ("prof.info@dess.local", "Hery Rakotomalala (démo)", "PROFESSOR", None),
    ("prof.droit@dess.local", "Niry Rasoa (démo)", "PROFESSOR", None),
    ("prof.eco-gestion@dess.local", "Mamy Andria (démo)", "PROFESSOR", None),
    ("prof.math-physique@dess.local", "Tiana Rabe (démo)", "PROFESSOR", None),
    ("prof.medecine@dess.local", "Voahangy Randria (démo)", "PROFESSOR", None),
    ("prof.lettres@dess.local", "Sahondra Ranaivo (démo)", "PROFESSOR", None),
    ("prof.ens-espa@dess.local", "Jean Razafy (démo)", "PROFESSOR", None),
    ("prof.essa@dess.local", "Miora Ravelo (démo)", "PROFESSOR", None),
    ("ua.gl.teacher@dess.local", "Hery Rakoto (démo)", "PROFESSOR", None),
    ("ua.gl.student1@dess.local", "Miora Ranaivo (démo)", "STUDENT", None),
    ("admin-sciences@dess.local", "Admin Sciences (démo)", "ADMIN", "ua-sciences"),
    ("admin-info@dess.local", "Admin Informatique (démo)", "ADMIN", "ua-sciences-info"),
]
print("BEGIN;")
for username, display, roles, scope in accounts:
    scope_sql = "NULL" if scope is None else "'" + scope + "'"
    print(
        "INSERT INTO security_account (id, username, display_name, password_hash, active, roles, scope_unit_id) "
        f"VALUES (md5('ua-demo-account-' || '{username}')::uuid, '{username}', '{display}', '{encoded}', TRUE, '{roles}', {scope_sql}) "
        "ON CONFLICT (username) DO UPDATE SET display_name = EXCLUDED.display_name, "
        "password_hash = EXCLUDED.password_hash, active = TRUE, roles = EXCLUDED.roles, "
        "scope_unit_id = EXCLUDED.scope_unit_id;"
    )
print("COMMIT;")
PY
else
    echo "DESS_DEMO_PASSWORD absent : comptes démo non touchés."
fi

echo "Vérification démo :"
"${psql_cmd[@]}" -Atc "
SELECT 'groupes_ua=' || count(*) FROM student_group WHERE owning_unit_id LIKE 'ua-%';
SELECT 'etudiants_ua=' || count(*) FROM app_user WHERE id >= 9200000 AND role = 'STUDENT';
SELECT 'professeurs_demo=' || count(*) FROM teacher WHERE id >= 9300000;
SELECT 'affectations_demo=' || count(*) FROM course_offering_teacher WHERE teacher_person_id >= 9300000 OR teacher_person_id = 9101;
SELECT 'examens_ue1=' || count(*) FROM assessment WHERE title LIKE 'Examen %UE1%';
SELECT 'sessions_actives_sans_candidat=' || count(*) FROM exam_session s
 WHERE s.status = 'ACTIVE'
   AND NOT EXISTS (SELECT 1 FROM exam_session_candidate c WHERE c.session_id = s.id);
SELECT 'aina_groupes=' || count(*) FROM group_enrollment WHERE student_id = 9401;
SELECT 'aina_programme=' || count(*) FROM program_enrollment WHERE student_id = 9401 AND status = 'ACTIVE';
"
echo "Seed démo UA prêt. Relancer la même commande ne crée pas de doublons."
