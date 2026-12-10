// RSA Secret Messenger: this file only draws things.
// Every RSA calculation is done by the Java server (see MessengerServer.java).

// ===================== Talking to Java =====================

async function callJava(path, fields) {
  const response = await fetch(path, { method: "POST", body: new URLSearchParams(fields) });
  const answer = await response.json();
  if (!response.ok) {
    throw new Error(answer.error);
  }
  return answer;
}

// ===================== What has happened so far =====================

const state = {
  keys: null,        // Bob's values: { p, q, n, phi, e, d }
  sent: null,        // the message on the network: { message, numbers, cipher }
};

const $ = id => document.getElementById(id);

// ===================== Step 1: Bob makes his keys =====================

$("key-form").addEventListener("submit", async event => {
  event.preventDefault();
  $("key-error").textContent = "";
  try {
    const keys = await callJava("/api/keys", { p: $("p").value, q: $("q").value, e: $("e").value });
    state.keys = keys;
    state.sent = null;
    resetConversation();
    showKeys(keys);
    markStep(2);
    log("🔑", `Bob made new keys from p = ${keys.p}, q = ${keys.q}, e = ${keys.e}: public (${keys.n}, ${keys.e}), private (${keys.n}, ${keys.d}).`);
  } catch (error) {
    $("key-error").textContent = error.message;
  }
});

// The example buttons just fill in p, q and e
document.querySelectorAll(".presets button").forEach(button => {
  button.addEventListener("click", () => {
    $("p").value = button.dataset.p;
    $("q").value = button.dataset.q;
    $("e").value = button.dataset.e;
  });
});

function showKeys(keys) {
  $("key-steps").replaceChildren(
    line(`p = ${keys.p}, q = ${keys.q}`, "two different primes"),
    line(`n = p · q = ${keys.n}`, ""),
    line(`φ(n) = (p − 1)(q − 1) = ${keys.p - 1} · ${keys.q - 1} = ${keys.phi}`, ""),
    line(`e = ${keys.e}`, "gcd(e, φ(n)) = 1, so e has an inverse"),
    line(`d = ${keys.d}`, "found with extended Euclid, so (e · d) mod φ(n) = 1"),
  );
  $("public-key").textContent = `(n, e) = (${keys.n}, ${keys.e})`;
  $("private-key").textContent = `(n, d) = (${keys.n}, ${keys.d})`;
  $("wrong-d").value = keys.e;
  $("bob-keys").hidden = false;
  $("share").disabled = false;
}

// ===================== Step 2: Bob sends his public key to Alice =====================

$("share").addEventListener("click", async () => {
  $("share").disabled = true;
  await travel("🔑", "bob", "alice");

  const { n, e } = state.keys;
  $("alice-key").textContent = `Bob's public key: (n, e) = (${n}, ${e})`;
  $("alice-key").classList.add("has-key");
  $("eva-knows").textContent = `Bob's public key (n, e) = (${n}, ${e}). Not d.`;
  $("send").disabled = false;
  markStep(3);
  log("📤", `Bob sent his public key (${n}, ${e}) to Alice. Eva saw it too, and that is fine.`);
});

// ===================== Step 3 + 4: Alice encrypts and sends, Eva intercepts =====================

$("send").addEventListener("click", async () => {
  $("alice-error").textContent = "";
  const message = $("message").value;
  try {
    const answer = await callJava("/api/encrypt", { message });
    state.sent = { message, numbers: answer.numbers, cipher: answer.cipher };
  } catch (error) {
    $("alice-error").textContent = error.message;
    return;
  }

  showAliceTable(state.sent);
  log("✉️", `Alice encrypted "${message}" into [${state.sent.cipher.join(", ")}] and sent it.`);
  $("send").disabled = true;

  // Eva intercepts halfway, Bob receives at the end
  await travel("✉️", "alice", "bob", () => {
    showWhatEvaSees(state.sent);
    markStep(4);
  });

  $("inbox-cipher").textContent = `[${state.sent.cipher.join(", ")}]`;
  $("bob-inbox").hidden = false;
  $("bob-result").hidden = true;
  $("wrong-message").textContent = "";
  $("send").disabled = false;
  markStep(5);
});

function showAliceTable({ message, numbers, cipher }) {
  const { n, e } = state.keys;
  const characters = Array.from(message); // splits by code point, like Java's codePoints()
  $("alice-table").replaceChildren(...numbers.map((m, i) =>
    row([show(characters[i]), m, cipher[i]],
      () => showTrace(`Alice encrypts '${show(characters[i])}': c = ${m}^${e} mod ${n}`, m, e, n))));
  $("alice-result").hidden = false;
}

function showWhatEvaSees({ message, cipher }) {
  $("eva-original").textContent = message;
  $("eva-cipher").textContent = `[${cipher.join(", ")}]`;
  $("eva-garbled").textContent = cipher.map(asCharacter).join("");
  $("crack-result").hidden = true;
  $("eva-intercepted").hidden = false;

  $("eva").classList.remove("intercepting");
  void $("eva").offsetWidth; // restart the flash animation
  $("eva").classList.add("intercepting");
  log("🕵️", `Eva intercepted ${cipher.length} numbers. Without d they are just noise to her.`);
}

// Eva's last chance: factor n
$("crack").addEventListener("click", async () => {
  $("eva-error").textContent = "";
  try {
    const answer = await callJava("/api/crack", { cipher: state.sent.cipher.join(",") });
    const { n, e } = state.keys;
    $("crack-result").replaceChildren(
      line(`Factor n = ${n} with trial division`, `tried ${answer.attempts} divisors → p = ${answer.p}, q = ${answer.q}`),
      line(`φ(n) = (p − 1)(q − 1) = ${answer.phi}`, ""),
      line(`d = modInverse(${e}, ${answer.phi}) = ${answer.d}`, answer.d === state.keys.d ? "the same d as Bob's!" : ""),
      line(`Decrypted: "${answer.message}"`, ""),
      line("Why this worked", `n has only ${String(n).length} digits. A real RSA n has about 617 digits, ` +
        "and trial division would need around 10^308 attempts."),
    );
    $("crack-result").hidden = false;
    log("💥", `Eva factored n = ${n} in ${answer.attempts} attempts and read "${answer.message}". Small primes are not safe.`);
  } catch (error) {
    $("eva-error").textContent = error.message;
  }
});

// ===================== Step 5: Bob decrypts =====================

$("decrypt").addEventListener("click", async () => {
  $("bob-error").textContent = "";
  try {
    const answer = await callJava("/api/decrypt", { cipher: state.sent.cipher.join(",") });
    showBobTable(answer);
    $("bob-message").textContent = answer.message;
    markStep(6);
    const same = answer.message === state.sent.message;
    log(same ? "✅" : "⚠️", `Bob decrypted the message with d = ${state.keys.d}: "${answer.message}"` +
      (same ? ", the same as Alice wrote." : ", which is NOT what Alice wrote."));
  } catch (error) {
    $("bob-error").textContent = error.message;
  }
});

function showBobTable({ numbers, message }) {
  const { n, d } = state.keys;
  const cipher = state.sent.cipher;
  const characters = Array.from(message);
  $("bob-table").replaceChildren(...cipher.map((c, i) =>
    row([c, numbers[i], show(characters[i])],
      () => showTrace(`Bob decrypts ${c}: m = ${c}^${d} mod ${n}`, c, d, n))));
  $("bob-result").hidden = false;
}

$("decrypt-wrong").addEventListener("click", async () => {
  $("bob-error").textContent = "";
  try {
    const wrongD = $("wrong-d").value;
    const answer = await callJava("/api/decrypt-wrong-key", { cipher: state.sent.cipher.join(","), d: wrongD });
    $("wrong-message").textContent = answer.message;
    log("❌", `Bob tried the wrong key d = ${wrongD} and got "${answer.message}". Only the right d works.`);
  } catch (error) {
    $("bob-error").textContent = error.message;
  }
});

// ===================== Step-by-step calculation (Square-and-Multiply) =====================

async function showTrace(title, base, exponent, modulus) {
  const steps = await callJava("/api/trace", { base, exponent, modulus });
  $("trace-title").textContent = title;
  $("trace-table").replaceChildren(...steps.map((step, i) => {
    const tr = row([i === 0 ? "Start" : i, step.exponent, Number(step.exponent).toString(2),
      step.base, step.result, step.explanation]);
    if (i === steps.length - 1) tr.className = "final";
    return tr;
  }));
  const loops = steps.length - 1;
  $("trace-summary").textContent = `Answer: ${steps[loops].result}. ` +
    `Square-and-Multiply needed ${loops} loop iterations (one per bit in ${exponent}). ` +
    `The naive loop would need ${exponent} multiplications.`;
  $("trace").hidden = false;
  $("trace").scrollIntoView({ behavior: "smooth", block: "start" });
}

// ===================== Animation: something travels along the network =====================

const TRAVEL_TIME = 1600; // milliseconds

function travel(icon, from, to, onHalfway = () => {}) {
  const traveller = $("traveller");
  const wire = $("wire");
  const leftEnd = 0;
  const rightEnd = wire.clientWidth - 44;

  traveller.textContent = icon;
  traveller.hidden = false;
  traveller.style.transition = "none";
  traveller.style.left = (from === "alice" ? leftEnd : rightEnd) + "px";
  void traveller.offsetWidth; // let the browser draw the start position first

  traveller.style.transition = `left ${TRAVEL_TIME}ms ease-in-out`;
  traveller.style.left = (to === "alice" ? leftEnd : rightEnd) + "px";

  setTimeout(onHalfway, TRAVEL_TIME / 2);
  return new Promise(done => setTimeout(() => {
    traveller.hidden = true;
    done();
  }, TRAVEL_TIME));
}

// ===================== Small helpers =====================

/** Marks the steps before `step` as done and `step` as the current one. */
function markStep(step) {
  document.querySelectorAll("#steps li").forEach(li => {
    const number = Number(li.dataset.step);
    li.className = number < step ? "done" : number === step ? "current" : "";
  });
}

/** When Bob makes new keys, the old conversation cannot be used any more. */
function resetConversation() {
  $("alice-key").textContent = "Waiting for Bob's public key…";
  $("alice-key").classList.remove("has-key");
  $("send").disabled = true;
  $("alice-result").hidden = true;
  $("eva-knows").textContent = "nothing yet";
  $("eva-intercepted").hidden = true;
  $("bob-inbox").hidden = true;
  $("trace").hidden = true;
}

function line(main, note) {
  const li = document.createElement("li");
  const bold = document.createElement("b");
  bold.textContent = main;
  li.append(bold);
  if (note) li.append(`: ${note}`);
  return li;
}

function row(cells, onClick) {
  const tr = document.createElement("tr");
  cells.forEach(value => {
    const td = document.createElement("td");
    td.textContent = value;
    tr.append(td);
  });
  if (onClick) {
    tr.title = "Click to see the calculation step by step";
    tr.addEventListener("click", onClick);
  }
  return tr;
}

/** Makes spaces visible in the tables. */
function show(character) {
  return character === " " ? "␣" : character;
}

/** What Eva would see if she read the cipher numbers as characters. */
function asCharacter(number) {
  const isValid = number >= 32 && number <= 0x10FFFF && (number < 0xD800 || number > 0xDFFF);
  return isValid ? String.fromCodePoint(number) : "?";
}

function log(icon, text) {
  const history = $("history");
  if (history.querySelector(".hint")) history.replaceChildren();
  const li = document.createElement("li");
  const time = document.createElement("time");
  time.textContent = new Date().toLocaleTimeString();
  li.append(time, `${icon} ${text}`);
  history.append(li);
}

markStep(1);
