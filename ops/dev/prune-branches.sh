#!/usr/bin/env bash
#
# Lists, and on request deletes, the remote branches that hold no commit of their own.
#
set -euo pipefail

usage()
{
    cat <<EOF
Usage: $(basename "$0") [--apply] [--remote NAME] [--base BRANCH]... [-h|--help]

Lists the branches of the remote that have no unique commit: every commit is already
in a base branch, either as the same commit or as an equivalent patch (git cherry).
Without --apply nothing changes; the script only prints what it would delete.

A branch merged with "squash and merge" still looks unique to Git. It is kept and
listed as active; delete it by hand once you have checked it.

Options:
  --apply          Delete the listed branches on the remote (git push --delete).
  --remote NAME    Remote to clean. Default: origin.
  --base BRANCH    Base branch; repeat for several. Default: dev and main.
  -h, --help       Show this help.

main, dev, HEAD and the bases are never deleted.

Exit codes: 0 success, 1 a deletion or a Git command failed, 64 usage error.
EOF
}

apply="false"
remote="origin"
bases=()

while (( $# > 0 ))
do
    case "$1" in
        --apply)
            apply="true"
            ;;
        --remote)
            [[ $# -ge 2 ]] || { usage >&2; exit 64; }
            remote="$2"
            shift
            ;;
        --base)
            [[ $# -ge 2 ]] || { usage >&2; exit 64; }
            bases+=("$2")
            shift
            ;;
        -h|--help)
            usage
            exit 0
            ;;
        *)
            usage >&2
            exit 64
            ;;
    esac
    shift
done

(( ${#bases[@]} > 0 )) || bases=(dev main)

git fetch --quiet --prune "$remote"

base_refs=()
for base in "${bases[@]}"
do
    if git rev-parse --verify --quiet "refs/remotes/$remote/$base" >/dev/null
    then
        base_refs+=("$remote/$base")
    fi
done
(( ${#base_refs[@]} > 0 )) || { echo "error: none of the bases exist on $remote: ${bases[*]}" >&2; exit 1; }

#
# Returns 0 when every commit of the branch is already in one of the bases.
#
is_merged()
{
    local branch="$1" base

    # Commits reachable from the branch but from no base.
    if [[ -z "$(git rev-list --max-count=1 "$branch" --not "${base_refs[@]}")" ]]
    then
        return 0
    fi

    # Rebased or cherry-picked work: the patches exist in a base under other commit ids.
    for base in "${base_refs[@]}"
    do
        if ! git cherry "$base" "$branch" | grep -q '^+'
        then
            return 0
        fi
    done
    return 1
}

merged=()
active=()
while IFS= read -r branch
do
    name="${branch#"$remote"/}"
    case "$name" in
        HEAD|main|dev|"$remote")
            continue
            ;;
    esac
    if printf '%s\n' "${bases[@]}" | grep -qx "$name"
    then
        continue
    fi

    if is_merged "$branch"
    then
        merged+=("$name")
    else
        active+=("$name")
    fi
done < <(git for-each-ref --format='%(refname:short)' "refs/remotes/$remote/")

echo "Bases: ${base_refs[*]}"
echo "Active branches (kept): ${#active[@]}"
printf '  %s\n' "${active[@]+"${active[@]}"}"
echo "Branches with no unique commit: ${#merged[@]}"
printf '  %s\n' "${merged[@]+"${merged[@]}"}"

if (( ${#merged[@]} == 0 ))
then
    echo "Nothing to delete."
    exit 0
fi

if [[ "$apply" != "true" ]]
then
    echo "Simulation only. Run again with --apply to delete these ${#merged[@]} branches on $remote."
    exit 0
fi

status=0
for name in "${merged[@]}"
do
    if git push --quiet "$remote" --delete "$name"
    then
        echo "deleted $remote/$name"
    else
        echo "error: could not delete $remote/$name (protected branch or missing permission?)" >&2
        status=1
    fi
done
exit "$status"
