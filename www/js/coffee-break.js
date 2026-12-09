(function () {
    "use strict";

    document.addEventListener("DOMContentLoaded", function () {
        const api = window.VyuhApi;
        const store = window.VyuhStore;
        const boardElement = document.getElementById("chessBoard");
        if (!api || !store || !boardElement) return;

        const glyphs = {
            K: "♔", Q: "♕", R: "♖", B: "♗", N: "♘", P: "♙",
            k: "♚", q: "♛", r: "♜", b: "♝", n: "♞", p: "♟"
        };
        const phrases = [
            "Take a mindful break and return with fresh ideas",
            "Small steps make big projects feel easier",
            "Great teams build better things together"
        ];
        const trivia = [
            { question: "Which planet is known as the Red Planet?", answers: ["Venus", "Mars", "Jupiter"], correct: 1 },
            { question: "How many sides does a hexagon have?", answers: ["Five", "Six", "Eight"], correct: 1 },
            { question: "What is the largest ocean on Earth?", answers: ["Atlantic", "Indian", "Pacific"], correct: 2 }
        ];
        let board = [];
        let sideToMove = "w";
        let selected = null;
        let enPassant = null;
        let castling = {};
        let chessStarted = false;
        let chessFinished = false;
        let chessStartTime = 0;
        let chessClockTimer = null;
        let reflexTimer = null;
        let reflexReadyAt = 0;
        let sprintTimer = null;
        let sprintStartedAt = 0;
        let sprintRunning = false;
        let activeChallenge = null;
        let currentUserId = null;
        let teamMembers = [];

        function escapeHTML(value) {
            return String(value == null ? "" : value).replace(/[&<>"']/g, function (char) {
                return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#039;" }[char];
            });
        }

        function todayIndex() {
            const date = new Date();
            return Math.floor(Date.UTC(date.getUTCFullYear(), date.getUTCMonth(), date.getUTCDate()) / 86400000);
        }

        function startPosition() {
            board = [
                ["r", "n", "b", "q", "k", "b", "n", "r"],
                ["p", "p", "p", "p", "p", "p", "p", "p"],
                [null, null, null, null, null, null, null, null],
                [null, null, null, null, null, null, null, null],
                [null, null, null, null, null, null, null, null],
                [null, null, null, null, null, null, null, null],
                ["P", "P", "P", "P", "P", "P", "P", "P"],
                ["R", "N", "B", "Q", "K", "B", "N", "R"]
            ];
            sideToMove = "w";
            selected = null;
            enPassant = null;
            castling = { K: true, Q: true, k: true, q: true };
            chessFinished = false;
        }

        function inBounds(row, col) {
            return row >= 0 && row < 8 && col >= 0 && col < 8;
        }

        function isWhite(piece) {
            return piece === piece.toUpperCase();
        }

        function cloneCastling(rights) {
            return { K: rights.K, Q: rights.Q, k: rights.k, q: rights.q };
        }

        function makeMove(position, move) {
            const nextBoard = position.board.map(function (row) { return row.slice(); });
            const rights = cloneCastling(position.castling);
            const piece = nextBoard[move.fromRow][move.fromCol];
            const captured = nextBoard[move.toRow][move.toCol];

            nextBoard[move.fromRow][move.fromCol] = null;
            if (move.enPassant) nextBoard[move.fromRow][move.toCol] = null;
            nextBoard[move.toRow][move.toCol] = move.promotion ? (isWhite(piece) ? "Q" : "q") : piece;

            if (move.castle === "K") {
                nextBoard[move.toRow][5] = nextBoard[move.toRow][7];
                nextBoard[move.toRow][7] = null;
            } else if (move.castle === "Q") {
                nextBoard[move.toRow][3] = nextBoard[move.toRow][0];
                nextBoard[move.toRow][0] = null;
            }

            if (piece === "K") { rights.K = false; rights.Q = false; }
            if (piece === "k") { rights.k = false; rights.q = false; }
            if (move.fromRow === 7 && move.fromCol === 0 || move.toRow === 7 && move.toCol === 0 && captured === "R") rights.Q = false;
            if (move.fromRow === 7 && move.fromCol === 7 || move.toRow === 7 && move.toCol === 7 && captured === "R") rights.K = false;
            if (move.fromRow === 0 && move.fromCol === 0 || move.toRow === 0 && move.toCol === 0 && captured === "r") rights.q = false;
            if (move.fromRow === 0 && move.fromCol === 7 || move.toRow === 0 && move.toCol === 7 && captured === "r") rights.k = false;

            let nextEnPassant = null;
            if (piece.toLowerCase() === "p" && Math.abs(move.toRow - move.fromRow) === 2) {
                nextEnPassant = { row: (move.toRow + move.fromRow) / 2, col: move.fromCol };
            }
            return { board: nextBoard, castling: rights, enPassant: nextEnPassant };
        }

        function squareAttacked(position, targetRow, targetCol, byWhite) {
            for (let row = 0; row < 8; row += 1) {
                for (let col = 0; col < 8; col += 1) {
                    const piece = position.board[row][col];
                    if (!piece || isWhite(piece) !== byWhite) continue;
                    const kind = piece.toLowerCase();
                    const dr = targetRow - row;
                    const dc = targetCol - col;
                    if (kind === "p" && dr === (byWhite ? -1 : 1) && Math.abs(dc) === 1) return true;
                    if (kind === "n" && ((Math.abs(dr) === 2 && Math.abs(dc) === 1) || (Math.abs(dr) === 1 && Math.abs(dc) === 2))) return true;
                    if (kind === "k" && Math.max(Math.abs(dr), Math.abs(dc)) === 1) return true;
                    const diagonal = Math.abs(dr) === Math.abs(dc) && dr !== 0;
                    const straight = (dr === 0) !== (dc === 0);
                    if ((kind === "b" && !diagonal) || (kind === "r" && !straight) ||
                            (kind === "q" && !diagonal && !straight)) continue;
                    if (kind !== "b" && kind !== "r" && kind !== "q") continue;
                    const stepRow = Math.sign(dr);
                    const stepCol = Math.sign(dc);
                    let scanRow = row + stepRow;
                    let scanCol = col + stepCol;
                    let clear = true;
                    while (scanRow !== targetRow || scanCol !== targetCol) {
                        if (position.board[scanRow][scanCol]) { clear = false; break; }
                        scanRow += stepRow;
                        scanCol += stepCol;
                    }
                    if (clear) return true;
                }
            }
            return false;
        }

        function inCheck(position, white) {
            const king = white ? "K" : "k";
            for (let row = 0; row < 8; row += 1) {
                const col = position.board[row].indexOf(king);
                if (col >= 0) return squareAttacked(position, row, col, !white);
            }
            return true;
        }

        function legalMoves(position, white) {
            const moves = [];
            const add = function (fromRow, fromCol, toRow, toCol, extra) {
                if (!inBounds(toRow, toCol)) return;
                const target = position.board[toRow][toCol];
                if (target && (isWhite(target) === white || target.toLowerCase() === "k")) return;
                moves.push(Object.assign({ fromRow, fromCol, toRow, toCol }, extra || {}));
            };

            for (let row = 0; row < 8; row += 1) {
                for (let col = 0; col < 8; col += 1) {
                    const piece = position.board[row][col];
                    if (!piece || isWhite(piece) !== white) continue;
                    const kind = piece.toLowerCase();
                    if (kind === "p") {
                        const direction = white ? -1 : 1;
                        const startRow = white ? 6 : 1;
                        const one = row + direction;
                        if (inBounds(one, col) && !position.board[one][col]) {
                            add(row, col, one, col, { promotion: one === 0 || one === 7 });
                            const two = row + direction * 2;
                            if (row === startRow && !position.board[two][col]) add(row, col, two, col);
                        }
                        [-1, 1].forEach(function (offset) {
                            const nextCol = col + offset;
                            if (!inBounds(one, nextCol)) return;
                            const target = position.board[one][nextCol];
                            if (target && isWhite(target) !== white && target.toLowerCase() !== "k") {
                                add(row, col, one, nextCol, { promotion: one === 0 || one === 7 });
                            } else if (position.enPassant && position.enPassant.row === one && position.enPassant.col === nextCol) {
                                add(row, col, one, nextCol, { enPassant: true });
                            }
                        });
                    } else if (kind === "n") {
                        [[-2,-1],[-2,1],[-1,-2],[-1,2],[1,-2],[1,2],[2,-1],[2,1]]
                            .forEach(function (offset) { add(row, col, row + offset[0], col + offset[1]); });
                    } else if (kind === "k") {
                        for (let dr = -1; dr <= 1; dr += 1) {
                            for (let dc = -1; dc <= 1; dc += 1) {
                                if (dr || dc) add(row, col, row + dr, col + dc);
                            }
                        }
                        const homeRow = white ? 7 : 0;
                        const kingRight = white ? "K" : "k";
                        const queenRight = white ? "Q" : "q";
                        const enemyWhite = !white;
                        if (row === homeRow && col === 4 && !inCheck(position, white)) {
                            if (position.castling[kingRight] && !position.board[homeRow][5] && !position.board[homeRow][6] &&
                                    position.board[homeRow][7] === (white ? "R" : "r") &&
                                    !squareAttacked(position, homeRow, 5, enemyWhite) && !squareAttacked(position, homeRow, 6, enemyWhite)) {
                                add(row, col, homeRow, 6, { castle: "K" });
                            }
                            if (position.castling[queenRight] && !position.board[homeRow][1] && !position.board[homeRow][2] &&
                                    !position.board[homeRow][3] && position.board[homeRow][0] === (white ? "R" : "r") &&
                                    !squareAttacked(position, homeRow, 3, enemyWhite) && !squareAttacked(position, homeRow, 2, enemyWhite)) {
                                add(row, col, homeRow, 2, { castle: "Q" });
                            }
                        }
                    } else {
                        const directions = [];
                        if (kind === "b" || kind === "q") directions.push([-1,-1],[-1,1],[1,-1],[1,1]);
                        if (kind === "r" || kind === "q") directions.push([-1,0],[1,0],[0,-1],[0,1]);
                        directions.forEach(function (direction) {
                            let nextRow = row + direction[0];
                            let nextCol = col + direction[1];
                            while (inBounds(nextRow, nextCol)) {
                                const target = position.board[nextRow][nextCol];
                                if (target && isWhite(target) === white) break;
                                if (!target || target.toLowerCase() !== "k") add(row, col, nextRow, nextCol);
                                if (target) break;
                                nextRow += direction[0];
                                nextCol += direction[1];
                            }
                        });
                    }
                }
            }
            return moves.filter(function (move) {
                const next = makeMove(position, move);
                return !inCheck(next, white);
            });
        }

        function currentPosition() {
            return { board, castling, enPassant };
        }

        function setChessMessage(text) {
            document.getElementById("chessStatus").textContent = text;
        }

        function renderBoard() {
            const validMoves = chessStarted && !chessFinished && sideToMove === "w"
                ? legalMoves(currentPosition(), true)
                : [];
            boardElement.innerHTML = board.map(function (row, rowIndex) {
                return row.map(function (piece, colIndex) {
                    const isSelected = selected && selected.row === rowIndex && selected.col === colIndex;
                    const isTarget = selected && validMoves.some(function (move) {
                        return move.fromRow === selected.row && move.fromCol === selected.col &&
                            move.toRow === rowIndex && move.toCol === colIndex;
                    });
                    const classes = ["chess-square", (rowIndex + colIndex) % 2 ? "dark" : "light"];
                    if (isSelected) classes.push("selected");
                    if (isTarget) classes.push("target");
                    return `<button type="button" class="${classes.join(" ")}" role="gridcell" data-row="${rowIndex}" data-col="${colIndex}" aria-label="${piece ? glyphs[piece] : "Empty"} square ${8-rowIndex}${String.fromCharCode(97+colIndex)}">${piece ? glyphs[piece] : ""}</button>`;
                }).join("");
            }).join("");
        }

        function finishChess(result) {
            if (chessFinished) return;
            chessFinished = true;
            chessStarted = false;
            clearInterval(chessClockTimer);
            const score = result === "win" ? 1000 : result === "draw" ? 500 : 100;
            setChessMessage((result === "win" ? "You won!" : result === "draw" ? "Draw game." : "Bot wins.") + " +" + score + " points");
            recordScore("CHESS", score, document.getElementById("chessStatus"));
            renderBoard();
        }

        function playChessMove(move) {
            const next = makeMove(currentPosition(), move);
            board = next.board;
            castling = next.castling;
            enPassant = next.enPassant;
            sideToMove = sideToMove === "w" ? "b" : "w";
            selected = null;
            renderBoard();

            const nextMoves = legalMoves(currentPosition(), sideToMove === "w");
            if (!nextMoves.length) {
                const checked = inCheck(currentPosition(), sideToMove === "w");
                finishChess(checked ? (sideToMove === "b" ? "win" : "loss") : "draw");
                return;
            }
            const turnText = sideToMove === "w" ? "Your move" : "Bot is thinking...";
            document.getElementById("chessTurn").textContent = turnText;
            if (sideToMove === "b") {
                setTimeout(function () {
                    if (!chessStarted || chessFinished || sideToMove !== "b") return;
                    const botMoves = legalMoves(currentPosition(), false);
                    if (!botMoves.length) return;
                    const captures = botMoves.filter(function (candidate) {
                        return board[candidate.toRow][candidate.toCol] !== null;
                    });
                    const choices = captures.length && Math.random() > 0.35 ? captures : botMoves;
                    playChessMove(choices[Math.floor(Math.random() * choices.length)]);
                }, 450);
            } else if (inCheck(currentPosition(), true)) {
                setChessMessage("Check! Find a safe move.");
            } else {
                setChessMessage("Your turn. Choose a piece.");
            }
        }

        function beginChessGame() {
            startPosition();
            chessStarted = true;
            chessStartTime = Date.now();
            document.getElementById("chessTurn").textContent = "Your turn";
            setChessMessage("You play white. Tap a piece, then a highlighted square.");
            clearInterval(chessClockTimer);
            chessClockTimer = setInterval(function () {
                const seconds = Math.floor((Date.now() - chessStartTime) / 1000);
                document.getElementById("chessClock").textContent =
                    String(Math.floor(seconds / 60)).padStart(2, "0") + ":" +
                    String(seconds % 60).padStart(2, "0");
            }, 1000);
            renderBoard();
        }

        boardElement.addEventListener("click", function (event) {
            const square = event.target.closest("[data-row]");
            if (!square || !chessStarted || chessFinished || sideToMove !== "w") return;
            const row = Number(square.dataset.row);
            const col = Number(square.dataset.col);
            const legal = legalMoves(currentPosition(), true);
            if (selected) {
                const chosenMove = legal.find(function (move) {
                    return move.fromRow === selected.row && move.fromCol === selected.col &&
                        move.toRow === row && move.toCol === col;
                });
                if (chosenMove) {
                    playChessMove(chosenMove);
                    return;
                }
            }
            if (board[row][col] && isWhite(board[row][col])) {
                selected = { row, col };
            } else {
                selected = null;
            }
            renderBoard();
        });

        function setTab(tab) {
            document.querySelectorAll("[data-coffee-tab]").forEach(function (button) {
                const active = button.dataset.coffeeTab === tab;
                button.classList.toggle("active", active);
                button.setAttribute("aria-selected", String(active));
            });
            document.querySelectorAll(".coffee-panel").forEach(function (panel) {
                panel.hidden = panel.id !== "coffee-" + tab + "-panel";
            });
        }

        document.querySelectorAll("[data-coffee-tab]").forEach(function (button) {
            button.addEventListener("click", function () { setTab(button.dataset.coffeeTab); });
        });

        function getWorkspaceId() {
            return store.state.activeWorkspaceId || api.getActiveWorkspaceId();
        }

        function getWorkspaceIds() {
            const workspaces = Array.isArray(store.state.workspaces) ? store.state.workspaces : [];
            const ids = workspaces.map(function (workspace) {
                return Number(workspace.id);
            }).filter(function (id) {
                return Number.isFinite(id) && id > 0;
            });
            const activeId = Number(getWorkspaceId());
            if (Number.isFinite(activeId) && activeId > 0 && ids.indexOf(activeId) === -1) {
                ids.unshift(activeId);
            }
            return ids;
        }

        async function loadTeamMembers() {
            const activeId = Number(getWorkspaceId());
            const workspaces = Array.isArray(store.state.workspaces) ? store.state.workspaces : [];
            const memberGroups = await Promise.all(getWorkspaceIds().map(async function (id) {
                const workspace = workspaces.find(function (item) {
                    return Number(item.id) === id;
                });
                const members = id === activeId && Array.isArray(store.state.members)
                    ? store.state.members
                    : await api.workspaces.members(id);
                return {
                    workspaceId: id,
                    workspaceName: workspace && workspace.name ? workspace.name : "Workspace",
                    members: members
                };
            }));
            const uniqueMembers = new Map();
            memberGroups.forEach(function (group) {
                group.members.forEach(function (member) {
                    const userId = Number(member.userId);
                    if (!Number.isFinite(userId) || userId <= 0 || uniqueMembers.has(userId)) return;
                    uniqueMembers.set(userId, Object.assign({}, member, {
                        workspaceId: group.workspaceId,
                        workspaceName: group.workspaceName
                    }));
                });
            });
            teamMembers = Array.from(uniqueMembers.values());
        }

        async function recordScore(gameKey, score, statusElement) {
            const isChallengeGame = activeChallenge && activeChallenge.gameKey === gameKey;
            const challengeWorkspaceId = isChallengeGame
                ? Number(activeChallenge.workspaceId)
                : null;
            const wsId = challengeWorkspaceId || getWorkspaceId();
            if (!wsId) {
                if (statusElement) statusElement.textContent = "Join a workspace to save scores.";
                return;
            }
            if (statusElement) statusElement.textContent = "Saving score...";
            try {
                await api.coffeeGames.submitScore(wsId, gameKey, score);
                if (statusElement) statusElement.textContent = "Score saved to today's team leaderboard.";
                await refreshSocialData();
            } catch (error) {
                if (statusElement) statusElement.textContent = error.message || "Could not save your score.";
            }
            if (isChallengeGame) {
                try {
                    await api.coffeeGames.submitChallengeScore(
                        activeChallenge.workspaceId || wsId,
                        activeChallenge.id,
                        score
                    );
                    activeChallenge = null;
                    await refreshSocialData();
                } catch (error) {
                    if (statusElement) statusElement.textContent += " Challenge score: " + (error.message || "not saved.");
                }
            }
        }

        function renderLeaderboard(rows) {
            const target = document.getElementById("coffeeLeaderboard");
            if (!rows.length) {
                target.innerHTML = '<p class="coffee-muted">No scores yet today. Play a game to start the board.</p>';
                return;
            }
            target.innerHTML = rows.slice(0, 8).map(function (row, index) {
                return `<div class="coffee-leader-row"><span><i class="coffee-rank">${index + 1}</i>${escapeHTML(row.fullName)}</span><strong>${Number(row.points) || 0} XP</strong></div>`;
            }).join("");
        }

        function renderMembers() {
            const select = document.getElementById("challengeTeammate");
            const others = teamMembers.filter(function (member) {
                return Number(member.userId) !== Number(currentUserId);
            });
            document.getElementById("coffeeTeamCount").textContent =
                "Your teams: " + teamMembers.length + " players";
            select.innerHTML = others.length
                ? '<option value="">Choose someone across your teams</option>' + others.map(function (member) {
                    return `<option value="${Number(member.userId)}" data-workspace-id="${member.workspaceId}">${escapeHTML(member.fullName || member.email)} - ${escapeHTML(member.workspaceName)}</option>`;
                }).join("")
                : '<option value="">No other people in your workspaces</option>';
        }

        function renderChallenges(challenges) {
            const target = document.getElementById("coffeeChallengesList");
            if (!challenges.length) {
                target.innerHTML = '<p class="coffee-muted" style="margin-top:12px;">No team challenges yet.</p>';
                return;
            }
            target.innerHTML = challenges.map(function (challenge) {
                const outgoing = Number(challenge.challengerUserId) === Number(currentUserId);
                const ownScore = outgoing ? challenge.challengerScore : challenge.opponentScore;
                const otherScore = outgoing ? challenge.opponentScore : challenge.challengerScore;
                const otherName = outgoing ? challenge.opponentName : challenge.challengerName;
                const canPlay = challenge.status === "PENDING" && ownScore == null;
                const canDecline = challenge.status === "PENDING" && !outgoing && ownScore == null;
                return `<div class="coffee-challenge-row">
                    <span><strong>${escapeHTML(otherName)}</strong><br><span class="coffee-muted">${escapeHTML(challenge.gameKey.replace(/_/g, " "))} · ${escapeHTML(challenge.status)}${ownScore != null ? " · You " + ownScore : ""}${otherScore != null ? " · Them " + otherScore : ""}</span></span>
                    <span>${canPlay ? `<button type="button" class="coffee-secondary" data-play-challenge="${challenge.id}" data-workspace-id="${challenge.workspaceId}" data-game="${escapeHTML(challenge.gameKey)}">Play</button>` : ""}${canDecline ? ` <button type="button" class="coffee-secondary" data-decline-challenge="${challenge.id}" data-workspace-id="${challenge.workspaceId}">Decline</button>` : ""}</span>
                </div>`;
            }).join("");
        }

        async function loadChallenges(workspaceIds) {
            const challengeLists = await Promise.all(workspaceIds.map(function (id) {
                return api.coffeeGames.challenges(id);
            }));
            const uniqueChallenges = new Map();
            challengeLists.forEach(function (challenges) {
                (Array.isArray(challenges) ? challenges : []).forEach(function (challenge) {
                    uniqueChallenges.set(Number(challenge.id), challenge);
                });
            });
            return Array.from(uniqueChallenges.values()).sort(function (left, right) {
                return Date.parse(right.createdAt) - Date.parse(left.createdAt);
            });
        }

        async function refreshChallengeList() {
            const workspaceIds = getWorkspaceIds();
            if (!workspaceIds.length) return;
            try {
                renderChallenges(await loadChallenges(workspaceIds));
            } catch (error) {
                document.getElementById("challengeStatus").textContent =
                    error.message || "Could not refresh team challenges.";
            }
        }

        async function refreshSocialData() {
            const wsId = getWorkspaceId();
            if (!wsId) {
                document.getElementById("coffeeLeaderboard").innerHTML =
                    '<p class="coffee-muted">Select a workspace to see team scores.</p>';
                return;
            }
            const leaderboardTarget = document.getElementById("coffeeLeaderboard");
            try {
                const [leaderboard, challenges] = await Promise.all([
                    api.coffeeGames.leaderboard(wsId),
                    loadChallenges(getWorkspaceIds())
                ]);
                renderLeaderboard(Array.isArray(leaderboard) ? leaderboard : []);
                renderChallenges(challenges);
            } catch (error) {
                const message = error.message || "Could not load team games. Check your connection.";
                leaderboardTarget.innerHTML =
                    `<p class="coffee-muted">${escapeHTML(message)}</p>`;
                document.getElementById("challengeStatus").textContent = message;
            }
        }

        document.getElementById("newChessGame").addEventListener("click", beginChessGame);
        document.getElementById("playChessBot").addEventListener("click", beginChessGame);

        document.getElementById("challengeTeamButton").addEventListener("click", function () {
            document.getElementById("challengeTeammate").focus();
            document.getElementById("challengeTeammate").scrollIntoView({ behavior: "smooth", block: "center" });
        });

        document.getElementById("sendChallenge").addEventListener("click", async function () {
            const message = document.getElementById("challengeStatus");
            const teammateSelect = document.getElementById("challengeTeammate");
            const opponentUserId = Number(teammateSelect.value);
            const selectedOption = teammateSelect.options[teammateSelect.selectedIndex];
            const challengeWorkspaceId = Number(selectedOption && selectedOption.dataset.workspaceId);
            const gameKey = document.getElementById("challengeGame").value;
            if (!opponentUserId || !challengeWorkspaceId) {
                message.textContent = "Choose someone from one of your workspaces first.";
                return;
            }
            const sendButton = document.getElementById("sendChallenge");
            sendButton.disabled = true;
            message.textContent = "Sending challenge...";
            try {
                await api.coffeeGames.createChallenge(challengeWorkspaceId, opponentUserId, gameKey);
                message.textContent = "Challenge sent! They can play it from Coffee Break.";
                await refreshSocialData();
            } catch (error) {
                message.textContent = error.message || "Could not send challenge.";
            } finally {
                sendButton.disabled = false;
            }
        });

        document.getElementById("coffeeChallengesList").addEventListener("click", async function (event) {
            const playButton = event.target.closest("[data-play-challenge]");
            const declineButton = event.target.closest("[data-decline-challenge]");
            if (playButton) {
                activeChallenge = {
                    id: Number(playButton.dataset.playChallenge),
                    workspaceId: Number(playButton.dataset.workspaceId),
                    gameKey: playButton.dataset.game
                };
                if (activeChallenge.gameKey === "CHESS") {
                    setTab("board");
                    beginChessGame();
                } else if (activeChallenge.gameKey === "REFLEX") {
                    setTab("arcade");
                    startReflex();
                } else if (activeChallenge.gameKey === "WORD_SPRINT") {
                    setTab("arcade");
                    startSprint();
                } else {
                    setTab("daily");
                    startTrivia();
                }
            } else if (declineButton) {
                try {
                    await api.coffeeGames.declineChallenge(
                        declineButton.dataset.workspaceId,
                        declineButton.dataset.declineChallenge
                    );
                    await refreshSocialData();
                } catch (error) {
                    document.getElementById("challengeStatus").textContent =
                        error.message || "Could not decline this challenge.";
                }
            }
        });

        async function startReflex() {
            const button = document.getElementById("startReflex");
            const status = document.getElementById("reflexStatus");
            if (reflexReadyAt) {
                if (Date.now() < reflexReadyAt) {
                    clearTimeout(reflexTimer);
                    reflexReadyAt = 0;
                    button.textContent = "Play";
                    button.style.background = "";
                    status.textContent = "Too soon! Wait for green, then tap.";
                    return;
                }
                const score = Math.max(100, 1000 - (Date.now() - reflexReadyAt));
                reflexReadyAt = 0;
                button.textContent = "Play again";
                button.style.background = "";
                status.textContent = "Nice reflex! " + (1000 - score) + " ms · +" + score + " points.";
                await recordScore("REFLEX", score, status);
                return;
            }
            button.textContent = "Wait...";
            button.style.background = "#f3bb63";
            status.textContent = "Tap only when the button turns green.";
            reflexTimer = setTimeout(function () {
                reflexReadyAt = Date.now();
                button.textContent = "TAP!";
                button.style.background = "#18a978";
            }, 900 + Math.random() * 2100);
        }

        document.getElementById("startReflex").addEventListener("click", startReflex);

        const phrase = phrases[todayIndex() % phrases.length];
        document.getElementById("sprintPhrase").textContent = "“" + phrase + "”";
        document.getElementById("sprintInput").disabled = true;

        function startSprint() {
            const input = document.getElementById("sprintInput");
            const status = document.getElementById("sprintStatus");
            if (sprintRunning) return;
            input.disabled = false;
            input.value = "";
            input.focus();
            sprintStartedAt = Date.now();
            sprintRunning = true;
            status.textContent = "Type the phrase exactly. The clock is running!";
            clearTimeout(sprintTimer);
            sprintTimer = setTimeout(finishSprint, 30_000);
        }

        async function finishSprint() {
            if (!sprintRunning) return;
            sprintRunning = false;
            clearTimeout(sprintTimer);
            const input = document.getElementById("sprintInput");
            input.disabled = true;
            const correct = input.value.trim().toLowerCase() === phrase.toLowerCase();
            const elapsed = Math.max(1, Math.floor((Date.now() - sprintStartedAt) / 1000));
            const score = correct ? Math.max(100, 1000 - elapsed * 8) : 0;
            const status = document.getElementById("sprintStatus");
            status.textContent = correct ? "Completed in " + elapsed + " sec · +" + score + " points." : "Phrase not quite right. Try again!";
            if (correct) await recordScore("WORD_SPRINT", score, status);
        }

        document.getElementById("startSprint").addEventListener("click", startSprint);
        document.getElementById("sprintInput").addEventListener("input", function () {
            if (sprintRunning && this.value.trim().toLowerCase() === phrase.toLowerCase()) finishSprint();
        });
        document.getElementById("sprintInput").addEventListener("keydown", function (event) {
            if (event.key === "Enter") {
                event.preventDefault();
                finishSprint();
            }
        });

        const dailyTrivia = trivia[todayIndex() % trivia.length];
        let triviaDone = false;

        function renderTrivia() {
            document.getElementById("triviaQuestion").innerHTML = `
                <h3 style="margin:12px 0;">${escapeHTML(dailyTrivia.question)}</h3>
                <div class="coffee-game-grid">${dailyTrivia.answers.map(function (answer, index) {
                    return `<button type="button" class="coffee-secondary" data-trivia-answer="${index}">${escapeHTML(answer)}</button>`;
                }).join("")}</div>`;
        }

        async function startTrivia() {
            if (triviaDone) {
                document.getElementById("triviaStatus").textContent = "Today's trivia is complete. Come back tomorrow!";
                return;
            }
            triviaDone = true;
            const answer = document.querySelector("[data-trivia-answer].coffee-selected");
            const selectedAnswer = answer ? Number(answer.dataset.triviaAnswer) : null;
            const correct = selectedAnswer === dailyTrivia.correct;
            const score = correct ? 1000 : 100;
            const status = document.getElementById("triviaStatus");
            status.textContent = correct ? "Correct! +" + score + " points." : "Good try! Today's answer is " + dailyTrivia.answers[dailyTrivia.correct] + ".";
            await recordScore("TRIVIA", score, status);
            document.querySelectorAll("[data-trivia-answer]").forEach(function (button) {
                button.disabled = true;
                button.classList.toggle("coffee-selected", Number(button.dataset.triviaAnswer) === dailyTrivia.correct);
            });
        }

        document.getElementById("triviaQuestion").addEventListener("click", function (event) {
            const answer = event.target.closest("[data-trivia-answer]");
            if (!answer || triviaDone) return;
            document.querySelectorAll("[data-trivia-answer]").forEach(function (button) {
                button.classList.toggle("coffee-selected", button === answer);
            });
        });
        const triviaSubmit = document.createElement("button");
        triviaSubmit.type = "button";
        triviaSubmit.className = "coffee-primary coffee-wide";
        triviaSubmit.textContent = "Submit answer";
        triviaSubmit.addEventListener("click", startTrivia);
        document.getElementById("triviaQuestion").after(triviaSubmit);
        renderTrivia();

        document.querySelectorAll("[data-coffee-tab]").forEach(function (button) {
            button.addEventListener("click", function () {
                if (button.dataset.coffeeTab === "daily" && !triviaDone) renderTrivia();
            });
        });

        boardElement.setAttribute("aria-busy", "false");
        startPosition();
        renderBoard();

        store.init().then(function () {
            currentUserId = store.state.user && store.state.user.userId;
            return loadTeamMembers();
        }).then(function () {
            renderMembers();
            return refreshSocialData();
        }).catch(function (error) {
            document.getElementById("coffeeLeaderboard").innerHTML =
                `<p class="coffee-muted">${escapeHTML(error.message || "Could not load team data.")}</p>`;
            document.getElementById("challengeStatus").textContent =
                error.message || "Could not load people in your workspaces.";
        });

        window.addEventListener("focus", refreshChallengeList);
        window.setInterval(function () {
            if (document.visibilityState === "visible") refreshChallengeList();
        }, 30000);
    });
})();
