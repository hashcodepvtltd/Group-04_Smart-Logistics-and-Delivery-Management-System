import os
import subprocess

repo_dir = r"D:\Kalpa\Uni\MocroserviceAssignment\Group-04_Smart-Logistics-and-Delivery-Management-System"

def run_git(args, cwd=repo_dir):
    cmd = ["git"] + args
    res = subprocess.run(cmd, cwd=cwd, capture_output=True, text=True)
    if res.returncode != 0:
        print(f"FAILED: {' '.join(args)}\nError: {res.stderr}")
    else:
        print(f"OK: {' '.join(args)} -> {res.stdout.strip()}")
    return res

services = [
    # Member 1 Domain
    ("service/api-gateway", "services/api-gateway", "feat(gateway): implement reactive edge routing, JWT validation & CORS negotiation"),
    ("service/customer-service", "services/customer-service", "feat(customer): implement customer profile management & address domain"),
    ("service/product-service", "services/product-service", "feat(product): implement product catalog, SKU management & category domain"),
    ("service/inventory-service", "services/inventory-service", "feat(inventory): implement multi-warehouse stock reservation & availability check"),
    
    # Member 2 Domain
    ("service/order-service", "services/order-service", "feat(order): implement order orchestration, inventory check & RabbitMQ event publishing"),
    ("service/warehouse-service", "services/warehouse-service", "feat(warehouse): implement storage zones, pick-pack tasks & fulfillment consumer"),
    ("service/billing-service", "services/billing-service", "feat(billing): implement invoice generation, tax calculation & payment records"),
    ("service/notification-service", "services/notification-service", "feat(notification): implement multi-channel customer notification consumer"),
    
    # Member 3 Domain
    ("service/delivery-service", "services/delivery-service", "feat(delivery): implement driver assignment, dispatch milestones & transit updates"),
    ("service/tracking-service", "services/tracking-service", "feat(tracking): implement live GPS checkpoint logging & vehicle telemetry"),
    ("service/route-service", "services/route-service", "feat(route): implement route optimization & distance matrix calculation"),
    ("service/fleet-service", "services/fleet-service", "feat(fleet): implement vehicle fleet lifecycle & maintenance tracking"),
    ("feature/frontend-portal", "frontend", "feat(frontend): implement React 18 SPA portal, Keycloak OIDC authentication & telemetry stream")
]

print("=== CREATING SERVICE & FEATURE BRANCHES ===")
for branch, path, msg in services:
    print(f"\n--- Branch: {branch} ---")
    run_git(["checkout", "main"])
    run_git(["checkout", "-b", branch])
    run_git(["add", path])
    run_git(["commit", "-m", msg])

print("\n=== MERGING BRANCHES INTO MAIN ===")
run_git(["checkout", "main"])
for branch, path, msg in services:
    svc_name = os.path.basename(branch)
    run_git(["merge", branch, "--no-ff", "-m", f"Merge branch '{branch}' into main"])

print("\n=== FINAL BRANCH LIST ===")
run_git(["branch", "-a"])

print("\n=== GIT LOG SUMMARY ===")
run_git(["log", "--oneline", "--graph", "-n", "30"])
