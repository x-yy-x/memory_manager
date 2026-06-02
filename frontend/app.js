/* ===== 状态 ===== */
let serverMode = false;
let singleData = null;
let fifoData = null, lruData = null;
let currentStep = 0;
let compareStep = 0;
let isPlaying = false, playTimer = null, playSpeed = 500;
let comparePlaying = false, compareTimer = null, compareSpeed = 500;
let currentAlgo = 'fifo';

/* ===== DOM 引用 ===== */
const $ = id => document.getElementById(id);

/* ===== 初始化：检测服务模式 ===== */
async function detectServer() {
    try {
        const resp = await fetch('/api/ping');
        serverMode = resp.ok;
    } catch {
        serverMode = false;
    }
    if (serverMode) {
        $('server-controls').style.display = 'inline-flex';
        $('file-controls').style.display = 'none';
        $('compare-server-controls').style.display = 'inline';
        $('compare-file-controls').style.display = 'none';
        $('load-status').textContent = '✅ 服务模式 — 选择参数后点击 ▶ 运行';
        $('load-status').style.color = '#2f9e44';
    } else {
        $('server-controls').style.display = 'none';
        $('file-controls').style.display = 'flex';
        $('compare-server-controls').style.display = 'none';
        $('compare-file-controls').style.display = 'inline';
        loadSingleData();
    }
}

window.addEventListener('DOMContentLoaded', detectServer);

/* ===== 数据加载 ===== */
async function loadJSON(url) {
    if (location.protocol === 'file:') {
        throw new Error('file:// 协议不支持 fetch，请使用 npx http-server 或 --serve 模式');
    }
    const resp = await fetch(url);
    if (!resp.ok) throw new Error('HTTP ' + resp.status);
    return resp.json();
}

function setStatus(msg, isError) {
    const el = $('load-status');
    el.textContent = msg;
    el.style.color = isError ? '#e03131' : '#2f9e44';
}

/* ===== 服务模式：运行 ===== */
async function runServer() {
    const algo = currentAlgo;
    const seed = parseInt($('seed-input').value) || 42;
    setStatus('⏳ 运行 ' + algo.toUpperCase() + ' seed=' + seed + ' ...');
    try {
        const resp = await fetch('/api/run?algorithm=' + algo + '&seed=' + seed);
        if (!resp.ok) throw new Error('HTTP ' + resp.status);
        singleData = await resp.json();
        currentStep = 0;
        stopPlay();
        renderSingle();
        setStatus('✅ ' + algo.toUpperCase() + ' seed=' + seed + ' | 缺页: ' + singleData.totalPageFaults);
    } catch (e) {
        setStatus('❌ ' + e.message, true);
    }
}

/* ===== 单算法数据加载（文件模式） ===== */
async function loadSingleData() {
    if (serverMode) {
        await runServer();
        return;
    }
    const file = currentAlgo === 'fifo' ? '../result-fifo.json' : '../result-lru.json';
    try {
        singleData = await loadJSON(file);
    } catch {
        singleData = await loadJSON('../simulation-result.json');
    }
    currentStep = 0; stopPlay();
    renderSingle();
    setStatus('已加载 ' + singleData.algorithm.toUpperCase() + ' 数据');
}

/* ===== 对比数据加载 ===== */
async function loadComparisonData() {
    if (serverMode) {
        const seed = parseInt($('compare-seed-input').value) || 42;
        setStatus('⏳ 运行对比 seed=' + seed + ' ...');
        try {
            const resp = await fetch('/api/compare?seed=' + seed);
            if (!resp.ok) throw new Error('HTTP ' + resp.status);
            const data = await resp.json();
            fifoData = data.fifo;
            lruData = data.lru;
            compareStep = 0; stopComparePlay();
            $('compare-grid').style.display = 'grid';
            renderCompare();
            $('compare-hint-text').textContent = '✅ 对比完成 seed=' + seed + ' | FIFO缺页:' + fifoData.totalPageFaults + ' LRU缺页:' + lruData.totalPageFaults;
            $('load-status').textContent = '✅ 对比完成 seed=' + seed + ' | FIFO缺页:' + fifoData.totalPageFaults + ' LRU缺页:' + lruData.totalPageFaults;
        } catch (e) {
            setStatus('❌ ' + e.message, true);
        }
        return;
    }
    // 文件模式
    try {
        const [fifo, lru] = await Promise.all([
            loadJSON('../result-fifo.json').catch(() => null),
            loadJSON('../result-lru.json').catch(() => null)
        ]);
        fifoData = fifo; lruData = lru;
        compareStep = 0; stopComparePlay();
        if (!fifo && !lru) {
            $('compare-grid').style.display = 'none';
            $('compare-hint').style.display = 'block';
            setStatus('未找到对比数据', true);
            return;
        }
        $('compare-hint').style.display = 'none';
        $('compare-grid').style.display = 'grid';
        renderCompare();
        setStatus('对比数据已加载');
    } catch (e) {
        setStatus('对比加载失败: ' + e.message, true);
    }
}

/* ===== 算法切换 ===== */
function changeAlgorithm(algo) {
    currentAlgo = algo;
    document.querySelectorAll('.algo-btn').forEach(b => {
        b.classList.toggle('active', b.dataset.algo === algo);
    });
    stopPlay();
    if (serverMode) {
        setStatus('算法: ' + algo.toUpperCase() + '，点击 ▶ 运行');
    } else {
        loadSingleData();
    }
}

/* ===== 渲染：单算法视图 ===== */
function renderSingle() {
    if (!singleData) return;
    const d = singleData;
    if (d.steps.length === 0) return;

    $('algo-name').textContent = d.algorithm.toUpperCase();
    $('seed-name').textContent = d.seed;
    $('stat-total').textContent = d.config.totalInstructions;
    $('stat-faults').textContent = d.totalPageFaults;
    $('stat-fault-rate').textContent = (d.pageFaultRate * 100).toFixed(2) + '%';
    $('stat-hit-rate').textContent = (d.hitRate * 100).toFixed(2) + '%';

    renderStepSingle(currentStep);
    drawChartSingle();
    renderLogTableSingle();
}

function renderStepSingle(index) {
    if (!singleData) return;
    const step = singleData.steps[index];
    if (!step) return;
    const total = singleData.steps.length;
    const isFifo = singleData.algorithm === 'fifo';

    $('step-indicator-single').textContent = '(' + step.step + '/' + total + ')';
    $('detail-title-single').textContent = '步骤 ' + step.step + ' / ' + total;

    // FIFO → 按加载时间队列排序（loadTime升序，最早加载的排最左）
    // LRU  → 按最近访问时间降序排列（recencyTime降序，最近刚用的排最左）
    const sorted = sortFrames(step.memoryFrames, isFifo);
    renderMemoryFrames(sorted, 'memory-frames-single', step, isFifo);

    const srcLabel = formatSource(step.instruction.source);
    const algoLabel = isFifo
        ? '队列顺序：最早加载 → 最新加载（loadTime ↑）'
        : '使用链：最近使用 → 最久未使用（recencyTime ↓）';
    $('step-detail-single').innerHTML = ''
        + '<div class="detail-grid">'
        + '<div class="detail-item"><span class="label">指令号</span><span class="value">' + step.instruction.instructionNumber + '</span></div>'
        + '<div class="detail-item"><span class="label">来源</span><span class="value">' + srcLabel + '</span></div>'
        + '<div class="detail-item"><span class="label">页号</span><span class="value">' + step.pageNumber + '</span></div>'
        + '<div class="detail-item"><span class="label">页内偏移</span><span class="value">' + step.pageOffset + '</span></div>'
        + '<div class="detail-item"><span class="label">状态</span>'
        + '<span class="value ' + (step.isPageFault ? 'fault' : 'hit') + '">' + (step.isPageFault ? '⚠ 缺页' : '✓ 命中') + '</span></div>'
        + '<div class="detail-item"><span class="label">物理地址</span><span class="value">' + (step.physicalAddress !== null ? step.physicalAddress : '—') + '</span></div>'
        + '<div class="detail-item"><span class="label">内存块号</span><span class="value">' + (step.memoryFrameNumber !== null ? step.memoryFrameNumber : '—') + '</span></div>'
        + '<div class="detail-item"><span class="label">置换</span><span class="value">' + (step.replacement ? step.replacement.replace('→', ' → ') : '无') + '</span></div>'
        + '<div class="detail-item"><span class="label">累计缺页</span><span class="value fault">' + step.pageFaultCount + ' / ' + singleData.totalPageFaults + '</span></div>'
        + '<div class="detail-item"><span class="label">排列规则</span><span class="value">' + algoLabel + '</span></div>'
        + '</div>';
    highlightLogRow(index);
}

/**
 * 根据算法对内存块排序：
 *  - FIFO：按 loadTime 升序（最早加载的排最左，体现队列顺序）
 *  - LRU：按 recencyTime 降序（最近刚使用的排最左，体现使用链顺序）
 */
function sortFrames(frames, isFifo) {
    var sorted = [];
    for (var i = 0; i < frames.length; i++) {
        if (frames[i].pageNumber >= 0) sorted.push(frames[i]);
    }
    sorted.sort(function (a, b) {
        return isFifo ? a.loadTime - b.loadTime : b.recencyTime - a.recencyTime;
    });
    return sorted;
}

function renderMemoryFrames(sortedFrames, containerId, step, isFifo) {
    var container = $(containerId);
    if (!container) return;
    container.innerHTML = '';
    var total = 4;

    sortedFrames.forEach(function (mf) {
        var div = document.createElement('div');
        div.className = 'frame occupied';
        if (step) {
            if (step.isPageFault) {
                if (step.memoryFrameNumber === mf.frameNumber) {
                    div.classList.add('fault');
                }
            } else {
                if (step.memoryFrameNumber === mf.frameNumber) {
                    div.classList.add('hit');
                }
            }
        }
        if (isFifo) {
            div.innerHTML = '<span class="page-label">页' + mf.pageNumber + '</span>'
                + '<span class="frame-label">帧' + mf.frameNumber + ' #' + mf.loadTime + '</span>';
        } else {
            // LRU：显示使用链位置，recencyTime 越大表示越近使用
            div.innerHTML = '<span class="page-label">页' + mf.pageNumber + '</span>'
                + '<span class="frame-label">帧' + mf.frameNumber + ' ↑' + mf.recencyTime + '</span>';
        }
        container.appendChild(div);
    });

    var empty = total - sortedFrames.length;
    for (var i = 0; i < empty; i++) {
        var div = document.createElement('div');
        div.className = 'frame empty';
        div.innerHTML = '<span class="page-label">—</span><span class="frame-label">空闲</span>';
        container.appendChild(div);
    }
}

/* ===== 单步控制 ===== */
function nextStep() {
    if (!singleData) return;
    if (currentStep < singleData.steps.length - 1) { currentStep++; renderStepSingle(currentStep); drawChartSingle(); }
}
function prevStep() {
    if (currentStep > 0) { currentStep--; renderStepSingle(currentStep); drawChartSingle(); }
}
function goFirst() { currentStep = 0; renderStepSingle(currentStep); drawChartSingle(); }
function goLast() {
    if (!singleData) return;
    currentStep = singleData.steps.length - 1;
    renderStepSingle(currentStep); drawChartSingle();
}
function togglePlay() {
    if (isPlaying) { stopPlay(); return; }
    if (!singleData) return;
    isPlaying = true; $('btn-play').textContent = '⏸';
    playTimer = setInterval(function () {
        if (currentStep >= singleData.steps.length - 1) { stopPlay(); return; }
        nextStep();
    }, playSpeed);
}
function stopPlay() {
    isPlaying = false;
    var btn = $('btn-play');
    if (btn) btn.textContent = '▶';
    if (playTimer) { clearInterval(playTimer); playTimer = null; }
}
function setSpeed(ms) {
    playSpeed = +ms; $('speed-value').textContent = ms + 'ms';
    if (isPlaying) { stopPlay(); togglePlay(); }
}

/* ===== 图表：单算法 ===== */
function drawChartSingle() {
    if (!singleData) return;
    var canvas = $('chart-single'), ctx = canvas.getContext('2d');
    var steps = singleData.steps, total = steps.length;
    var w = canvas.width, h = canvas.height;
    var pad = { top: 20, bottom: 25, left: 40, right: 15 };
    var plotW = w - pad.left - pad.right, plotH = h - pad.top - pad.bottom;

    ctx.clearRect(0, 0, w, h);
    ctx.fillStyle = '#fafbfc'; ctx.fillRect(0, 0, w, h);

    ctx.strokeStyle = '#dee2e6'; ctx.lineWidth = 1;
    ctx.beginPath();
    ctx.moveTo(pad.left, pad.top); ctx.lineTo(pad.left, pad.top + plotH); ctx.lineTo(pad.left + plotW, pad.top + plotH);
    ctx.stroke();

    ctx.fillStyle = '#868e96'; ctx.font = '11px sans-serif'; ctx.textAlign = 'right';
    for (var i = 0; i <= 4; i++) {
        var y = pad.top + plotH - (plotH * i / 4);
        ctx.fillText((i * 25) + '%', pad.left - 5, y + 4);
        if (i > 0) { ctx.strokeStyle = '#f1f3f5'; ctx.beginPath(); ctx.moveTo(pad.left + 1, y); ctx.lineTo(pad.left + plotW, y); ctx.stroke(); }
    }
    ctx.textAlign = 'center';
    for (var i = 0; i <= 4; i++) {
        var x = pad.left + (plotW * i / 4);
        ctx.fillText(Math.round(total * i / 4), x, pad.top + plotH + 16);
    }

    ctx.strokeStyle = '#e03131'; ctx.lineWidth = 2; ctx.beginPath();
    for (var i = 0; i < steps.length; i++) {
        var x = pad.left + (plotW * i / (total - 1));
        var rate = i === 0 ? (steps[i].isPageFault ? 1 : 0) : (steps[i].pageFaultCount / (i + 1));
        var y = pad.top + plotH - (plotH * rate);
        i === 0 ? ctx.moveTo(x, y) : ctx.lineTo(x, y);
    }
    ctx.stroke();

    if (currentStep >= 0 && currentStep < steps.length) {
        var x = pad.left + (plotW * currentStep / (total - 1));
        var rate = currentStep === 0 ? (steps[0].isPageFault ? 1 : 0) : (steps[currentStep].pageFaultCount / (currentStep + 1));
        var y = pad.top + plotH - (plotH * rate);
        ctx.strokeStyle = '#1a1a2e'; ctx.lineWidth = 1; ctx.setLineDash([3, 3]);
        ctx.beginPath(); ctx.moveTo(x, pad.top); ctx.lineTo(x, pad.top + plotH); ctx.stroke();
        ctx.setLineDash([]);
        ctx.fillStyle = '#1a1a2e'; ctx.beginPath(); ctx.arc(x, y, 4, 0, Math.PI * 2); ctx.fill();
    }
}

/* ===== 日志表格 ===== */
function renderLogTableSingle() {
    if (!singleData) return;
    var tbody = document.querySelector('#log-table-single tbody');
    tbody.innerHTML = '';
    singleData.steps.forEach(function (step, i) {
        var tr = document.createElement('tr');
        if (i === currentStep) tr.className = 'active-row';
        else if (step.isPageFault) tr.className = 'fault-row';
        tr.innerHTML = ''
            + '<td>' + step.step + '</td>'
            + '<td>' + step.instruction.instructionNumber + '</td>'
            + '<td>' + formatSource(step.instruction.source) + '</td>'
            + '<td>' + step.pageNumber + '</td>'
            + '<td>' + step.pageOffset + '</td>'
            + '<td>' + (step.isPageFault ? '缺页' : '命中') + '</td>'
            + '<td>' + (step.memoryFrameNumber !== null ? step.memoryFrameNumber : '—') + '</td>'
            + '<td>' + (step.physicalAddress !== null ? step.physicalAddress : '—') + '</td>'
            + '<td>' + (step.replacement ? step.replacement.replace('→', '→') : '—') + '</td>'
            + '<td>' + step.pageFaultCount + '</td>';
        tr.addEventListener('click', function () { currentStep = i; renderStepSingle(i); drawChartSingle(); });
        tbody.appendChild(tr);
    });
}
function highlightLogRow(index) {
    var tbody = document.querySelector('#log-table-single tbody');
    tbody.querySelectorAll('tr').forEach(function (r, i) {
        r.classList.remove('active-row');
        if (i === index) { r.classList.add('active-row'); r.scrollIntoView({ block: 'nearest', behavior: 'smooth' }); }
    });
}

/* ===== 对比视图 ===== */
function renderCompare() {
    if (!fifoData && !lruData) return;
    var stepIdx = compareStep;
    var maxSteps = Math.max(fifoData ? fifoData.steps.length : 0, lruData ? lruData.steps.length : 0);
    if (stepIdx >= maxSteps) return;

    if (fifoData && fifoData.steps[stepIdx]) {
        var s = fifoData.steps[stepIdx];
        var sorted = sortFrames(s.memoryFrames, true);
        renderMemoryFrames(sorted, 'memory-frames-fifo', s, true);
        $('compare-step-fifo').textContent = '(' + s.step + '/' + fifoData.steps.length + ')';
        $('compare-stats-fifo').innerHTML = ''
            + '<div><span>缺页</span><span>' + fifoData.totalPageFaults + ' / ' + fifoData.config.totalInstructions + '</span></div>'
            + '<div><span>缺页率</span><span>' + (fifoData.pageFaultRate * 100).toFixed(2) + '%</span></div>';
    }
    if (lruData && lruData.steps[stepIdx]) {
        var s = lruData.steps[stepIdx];
        var sorted = sortFrames(s.memoryFrames, false);
        renderMemoryFrames(sorted, 'memory-frames-lru', s, false);
        $('compare-step-lru').textContent = '(' + s.step + '/' + lruData.steps.length + ')';
        $('compare-stats-lru').innerHTML = ''
            + '<div><span>缺页</span><span>' + lruData.totalPageFaults + ' / ' + lruData.config.totalInstructions + '</span></div>'
            + '<div><span>缺页率</span><span>' + (lruData.pageFaultRate * 100).toFixed(2) + '%</span></div>';
    }
    drawCompareChart();
}

function compareNextStep() {
    var maxSteps = Math.max(fifoData ? fifoData.steps.length : 0, lruData ? lruData.steps.length : 0);
    if (compareStep < maxSteps - 1) { compareStep++; renderCompare(); }
}
function comparePrevStep() { if (compareStep > 0) { compareStep--; renderCompare(); } }
function compareGoFirst() { compareStep = 0; renderCompare(); }
function compareGoLast() {
    var maxSteps = Math.max(fifoData ? fifoData.steps.length : 0, lruData ? lruData.steps.length : 0);
    compareStep = maxSteps - 1; renderCompare();
}
function toggleComparePlay() {
    if (comparePlaying) { stopComparePlay(); return; }
    comparePlaying = true; $('btn-compare-play').textContent = '⏸';
    var maxSteps = Math.max(fifoData ? fifoData.steps.length : 0, lruData ? lruData.steps.length : 0);
    compareTimer = setInterval(function () {
        if (compareStep >= maxSteps - 1) { stopComparePlay(); return; }
        compareNextStep();
    }, compareSpeed);
}
function stopComparePlay() {
    comparePlaying = false;
    var btn = $('btn-compare-play');
    if (btn) btn.textContent = '▶';
    if (compareTimer) { clearInterval(compareTimer); compareTimer = null; }
}

/* ===== 对比图表 ===== */
function drawCompareChart() {
    var canvas = $('chart-compare'), ctx = canvas.getContext('2d');
    var w = canvas.width, h = canvas.height;
    var pad = { top: 22, bottom: 25, left: 40, right: 120 };
    var plotW = w - pad.left - pad.right, plotH = h - pad.top - pad.bottom;

    ctx.clearRect(0, 0, w, h);
    ctx.fillStyle = '#fafbfc'; ctx.fillRect(0, 0, w, h);

    ctx.strokeStyle = '#dee2e6'; ctx.lineWidth = 1;
    ctx.beginPath(); ctx.moveTo(pad.left, pad.top); ctx.lineTo(pad.left, pad.top + plotH); ctx.lineTo(pad.left + plotW, pad.top + plotH); ctx.stroke();

    ctx.fillStyle = '#868e96'; ctx.font = '11px sans-serif'; ctx.textAlign = 'right';
    for (var i = 0; i <= 4; i++) {
        var y = pad.top + plotH - (plotH * i / 4);
        ctx.fillText((i * 25) + '%', pad.left - 5, y + 4);
        if (i > 0) { ctx.strokeStyle = '#f1f3f5'; ctx.beginPath(); ctx.moveTo(pad.left + 1, y); ctx.lineTo(pad.left + plotW, y); ctx.stroke(); }
    }
    var total = Math.max(fifoData ? fifoData.steps.length : 0, lruData ? lruData.steps.length : 0);
    ctx.textAlign = 'center';
    for (var i = 0; i <= 4; i++) {
        var x = pad.left + (plotW * i / 4);
        ctx.fillText(Math.round(total * i / 4) || 0, x, pad.top + plotH + 16);
    }

    function drawLine(data, color, dash, markerStyle) {
        if (!data) return;
        ctx.strokeStyle = color; ctx.lineWidth = 2.5; ctx.setLineDash(dash || []);
        ctx.beginPath();
        data.steps.forEach(function (step, i) {
            var x = pad.left + (plotW * i / (total - 1));
            var rate = step.pageFaultCount / (i + 1);
            var y = pad.top + plotH - (plotH * rate);
            i === 0 ? ctx.moveTo(x, y) : ctx.lineTo(x, y);
        });
        ctx.stroke();
        ctx.setLineDash([]);

        if (markerStyle) {
            for (var i = 0; i < data.steps.length; i += 40) {
                var step = data.steps[i];
                var x = pad.left + (plotW * i / (total - 1));
                var rate = step.pageFaultCount / (i + 1);
                var y = pad.top + plotH - (plotH * rate);
                ctx.fillStyle = color;
                if (markerStyle === 'circle') {
                    ctx.beginPath(); ctx.arc(x, y, 4, 0, Math.PI * 2); ctx.fill();
                } else {
                    ctx.beginPath();
                    ctx.moveTo(x - 4, y); ctx.lineTo(x, y - 4); ctx.lineTo(x + 4, y); ctx.lineTo(x, y + 4);
                    ctx.closePath(); ctx.fill();
                }
            }
        }
    }

    drawLine(fifoData, '#1c7ed6', [], 'circle');
    drawLine(lruData, '#e03131', [6, 4], 'diamond');

    // 图例
    ctx.font = '12px sans-serif'; ctx.textAlign = 'left';
    ctx.fillStyle = '#1c7ed6'; ctx.fillRect(w - 110, 8, 20, 3); ctx.fillText('FIFO', w - 85, 13);
    ctx.fillStyle = '#e03131';
    ctx.beginPath(); ctx.setLineDash([6, 4]); ctx.moveTo(w - 110, 23); ctx.lineTo(w - 90, 23); ctx.stroke(); ctx.setLineDash([]);
    ctx.fillText('LRU', w - 85, 27);

    // 差值标注
    if (fifoData && lruData && compareStep >= 0 && compareStep < total) {
        var fStep = fifoData.steps[Math.min(compareStep, fifoData.steps.length - 1)];
        var lStep = lruData.steps[Math.min(compareStep, lruData.steps.length - 1)];
        if (fStep && lStep) {
            var diff = fStep.pageFaultCount - lStep.pageFaultCount;
            var x = pad.left + (plotW * compareStep / (total - 1));
            var fRate = fStep.pageFaultCount / (compareStep + 1);
            var lRate = lStep.pageFaultCount / (compareStep + 1);
            var fY = pad.top + plotH - (plotH * fRate);
            var lY = pad.top + plotH - (plotH * lRate);

            ctx.fillStyle = '#1a1a2e'; ctx.font = 'bold 13px sans-serif'; ctx.textAlign = 'left';
            var diffText = diff > 0 ? '+ ' + diff : '' + diff;
            var diffColor = diff > 0 ? '#e03131' : diff < 0 ? '#1c7ed6' : '#868e96';
            ctx.fillStyle = diffColor;
            ctx.fillText('FIFO-LRU: ' + diffText, pad.left + plotW + 8, Math.min(fY, lY) + 4);
        }
    }

    if (compareStep >= 0 && compareStep < total) {
        var x = pad.left + (plotW * compareStep / (total - 1));
        ctx.strokeStyle = '#1a1a2e'; ctx.lineWidth = 1; ctx.setLineDash([3, 3]);
        ctx.beginPath(); ctx.moveTo(x, pad.top); ctx.lineTo(x, pad.top + plotH); ctx.stroke();
        ctx.setLineDash([]);
    }
}

/* ===== 模式切换 ===== */
function switchMode(mode) {
    stopPlay(); stopComparePlay();
    document.querySelectorAll('.tab').forEach(function (t) { t.classList.remove('active'); });
    document.querySelectorAll('.view').forEach(function (v) { v.classList.remove('active'); });
    if (mode === 'single') {
        $('tab-single').classList.add('active'); $('view-single').classList.add('active');
    } else {
        $('tab-compare').classList.add('active'); $('view-compare').classList.add('active');
        loadComparisonData();
    }
}

/* ===== 工具 ===== */
function formatSource(s) {
    switch (s) {
        case 'start': return '起始'; case 'sequential': return '顺序';
        case 'frontJump': return '前跳'; case 'backJump': return '后跳';
        default: return s;
    }
}
