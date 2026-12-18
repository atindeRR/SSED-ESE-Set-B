set -eo pipefail
export PATH="$HOME/setb316/bin:$PATH"
export KUBECONFIG="$PWD/.lab/kubeconfig"
mkdir -p .lab evidence
k() { kubectl --context kind-setb -n food-ordering "$@"; }
