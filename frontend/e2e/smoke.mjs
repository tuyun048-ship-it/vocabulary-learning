import assert from 'node:assert/strict'
import { mkdir } from 'node:fs/promises'
import path from 'node:path'
import { fileURLToPath } from 'node:url'
import { chromium } from 'playwright-core'

const BASE_URL = process.env.E2E_BASE_URL ?? 'http://127.0.0.1:5173'
const BROWSER_PATH =
  process.env.E2E_BROWSER_PATH ??
  'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe'
const ROOT = path.dirname(fileURLToPath(import.meta.url))
const SCREENSHOT_DIR = path.join(ROOT, 'screenshots')

const results = []

function forceText(value) {
  return String(value ?? '').trim()
}

function escapeRegExp(value) {
  return value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
}

async function step(name, fn) {
  const started = Date.now()
  try {
    await fn()
    results.push({ 测试项: name, 结果: '通过', 耗时: `${Date.now() - started} ms` })
    console.log(`[PASS] ${name}`)
  } catch (error) {
    results.push({
      测试项: name,
      结果: '失败',
      耗时: `${Date.now() - started} ms`,
      备注: error instanceof Error ? error.message : String(error),
    })
    console.error(`[FAIL] ${name}: ${error instanceof Error ? error.message : error}`)
    throw error
  }
}

async function api(page, pathname) {
  const result = await page.evaluate(async (url) => {
    const response = await fetch(url)
    return { status: response.status, json: await response.json() }
  }, pathname)
  return result
}

async function waitForWord(page) {
  await page.locator('.word-spelling').waitFor({ state: 'visible' })
}

async function waitForQuestionForm(page) {
  await page.locator('.question-input').waitFor({ state: 'visible' })
}

async function waitForResult(page) {
  await page.locator('.result-alert').waitFor({ state: 'visible' })
  return page.locator('.result-alert').innerText()
}

async function waitForNextQuestionOrComplete(page) {
  await page.waitForFunction(
    () => {
      if (document.body.innerText.includes('所有单词已完成')) return true
      return Boolean(document.querySelector('.question-input'))
    },
    null,
    { timeout: 15000 },
  )
}

async function answerGrammar(page) {
  const rows = page.locator('.grammar-row')
  const rowCount = await rows.count()
  for (let index = 0; index < rowCount; index += 1) {
    const sentence = forceText(await rows.nth(index).locator('.grammar-sentence').innerText())
    const correct = sentence.includes('yesterday')
      ? 'came'
      : sentence.includes('every day')
        ? 'comes'
        : 'learn'
    await rows.nth(index).locator('.el-select').click()
    await page.waitForTimeout(250)
    const visibleDropdown = page.locator('.el-select-dropdown:visible').last()
    await visibleDropdown.waitFor({ state: 'visible' })
    await visibleDropdown
      .locator('.el-select-dropdown__item')
      .filter({ hasText: new RegExp(`^\\s*${escapeRegExp(correct)}\\s*$`) })
      .click()
    await page.waitForTimeout(350)
  }
}

async function answerWithCurrentForm(page, spelling) {
  await waitForQuestionForm(page)

  const grammarList = page.locator('.grammar-list')
  const optionGroup = page.locator('.option-group')
  if (await grammarList.count()) {
    await answerGrammar(page)
  } else if (await optionGroup.count()) {
    const correctOption = optionGroup
      .locator('.el-radio')
      .filter({ hasText: new RegExp(`^\\s*${escapeRegExp(spelling)}\\s*$`) })
    await correctOption.first().waitFor({ state: 'visible' })
    await correctOption.first().click()
  } else {
    const input = page.locator('.question-input input, .question-input textarea').first()
    await input.waitFor({ state: 'visible' })
    await input.fill(spelling)
  }

  await page.getByRole('button', { name: /提交答案/ }).click()
  const resultText = await waitForResult(page)
  assert.match(resultText, /回答正确/, `答题结果应为正确，实际为：${resultText}`)
}

async function answerFirstQuestionWithRetry(page, spelling) {
  await waitForQuestionForm(page)
  const input = page.locator('.question-input input, .question-input textarea').first()
  await input.waitFor({ state: 'visible' })
  await input.fill('appl')
  await page.getByRole('button', { name: /提交答案/ }).click()
  const wrongText = await waitForResult(page)
  assert.match(wrongText, /回答错误/, `首次错误答案应显示错误，实际为：${wrongText}`)

  await waitForQuestionForm(page)
  await page.locator('.question-input input, .question-input textarea').first().fill(spelling)
  await page.getByRole('button', { name: /提交答案/ }).click()
  const correctText = await waitForResult(page)
  assert.match(correctText, /回答正确/, `重试正确答案应显示正确，实际为：${correctText}`)
  await page.getByText('本次即时重试不参与记忆算法证据。').waitFor({ state: 'visible' })
}

async function main() {
  await mkdir(SCREENSHOT_DIR, { recursive: true })
  const browser = await chromium.launch({
    executablePath: BROWSER_PATH,
    headless: true,
    args: ['--disable-gpu'],
  })
  const context = await browser.newContext({
    viewport: { width: 1440, height: 1000 },
    locale: 'zh-CN',
    timezoneId: 'Asia/Shanghai',
  })
  const page = await context.newPage()
  const pageErrors = []
  page.on('pageerror', (error) => pageErrors.push(error.message))
  page.on('console', (message) => {
    if (
      message.type() === 'error' &&
      !message.text().includes('Failed to load resource')
    ) {
      pageErrors.push(message.text())
    }
  })

  try {
    await step('首页加载、空状态和当前算法', async () => {
      await page.goto(`${BASE_URL}/`, { waitUntil: 'domcontentloaded' })
      await page.getByRole('button', { name: /开始首次学习/ }).first().waitFor()
      await page.getByText('当前算法').first().waitFor()
      await page.getByText('adaptive').first().waitFor()
      await page.getByText('还没有进行中的学习单元').waitFor()
      await page.getByText('完成学习后会自动生成复习计划').waitFor()
      await page.screenshot({ path: path.join(SCREENSHOT_DIR, 'home.png') })
    })

    await step('设置复习计划任务数', async () => {
      await page.goto(`${BASE_URL}/settings`, { waitUntil: 'domcontentloaded' })
      await page.getByText('每次首次学习单词数').waitFor()
      const settingsInputs = page.locator('.settings-form .el-input-number input')
      await settingsInputs.nth(2).fill('12')
      await page.getByRole('button', { name: '保存设置' }).click()
      await page.getByText('设置已保存，下一次新建单元或复习计划生效').waitFor()
      const settingsResponse = await api(page, '/api/v1/settings')
      assert.equal(settingsResponse.json.data.reviewTaskLimit, 12)

      await page.goto(`${BASE_URL}/`, { waitUntil: 'domcontentloaded' })
      await page.getByRole('button', { name: /开始首次学习/ }).first().waitFor()
    })

    await step('开始首次学习并加载当前单词', async () => {
      await page.getByRole('button', { name: /开始首次学习/ }).first().click()
      await page.waitForURL('**/learn/**')
      await waitForWord(page)
      const sessionResponse = await api(page, '/api/v1/learning/current')
      assert.equal(sessionResponse.status, 200)
      assert.equal(sessionResponse.json.data.sessionType, 'FIRST_LEARNING')
      assert.equal(sessionResponse.json.data.totalWords, 10)
      await page.screenshot({ path: path.join(SCREENSHOT_DIR, 'learning-first.png') })
    })

    await step('暂停与恢复学习单元', async () => {
      await page.getByRole('button', { name: /暂停/ }).click()
      await page.getByText('学习单元已暂停').waitFor()
      await page.getByRole('button', { name: /继续学习/ }).first().click()
      await page.getByRole('button', { name: /继续学习/ }).first().waitFor({ state: 'detached' })
      await waitForWord(page)
    })

    await step('自动完成 10 个单词、首题重试和关系掉落题', async () => {
      const sessionResponse = await api(page, '/api/v1/learning/current')
      const totalWords = sessionResponse.json.data.totalWords
      assert.equal(totalWords, 10)
      let answered = 0
      let sawGrammar = false

      while (answered < 35) {
        const complete = await page
          .getByText('所有单词已完成')
          .isVisible()
          .catch(() => false)
        if (complete) break
        await waitForQuestionForm(page)
        if (await page.locator('.grammar-list').count()) {
          sawGrammar = true
        }
        const spelling = forceText(await page.locator('.word-spelling').innerText())
        assert.ok(spelling, '当前单词拼写不应为空')
        if (answered === 0) {
          await answerFirstQuestionWithRetry(page, spelling)
        } else {
          await answerWithCurrentForm(page, spelling)
        }
        answered += 1
        await waitForNextQuestionOrComplete(page)
      }

      assert.ok(answered >= 20, `应至少完成 20 道题，实际 ${answered}`)
      assert.ok(sawGrammar, '三个关系词满缓冲后应触发一道语法掉落题')
      await page.getByText('所有单词已完成').waitFor({ state: 'visible' })
      const detail = await api(page, '/api/v1/learning/current')
      assert.equal(detail.json.data.phase, 'REMEDIAL')
      assert.equal(detail.json.data.completedWords, totalWords)
    })

    await step('完成学习单元并生成复习计划', async () => {
      await page.getByRole('button', { name: /完成学习单元/ }).click()
      await page.getByRole('button', { name: '确定' }).click()
      await page.getByRole('button', { name: /查看复习计划/ }).waitFor()
      await page.screenshot({ path: path.join(SCREENSHOT_DIR, 'learning-completed.png') })

      const planResponse = await api(page, '/api/v1/reviews/current')
      assert.equal(planResponse.status, 200)
      assert.equal(planResponse.json.data.taskCount, 12)
      assert.equal(planResponse.json.data.planData.taskLimit, 12)
      const algorithmResponse = await api(page, '/api/v1/algorithms/results?size=1')
      assert.equal(algorithmResponse.json.data.totalElements, 70)
    })

    await step('复习计划展示与完成任务', async () => {
      await page.getByRole('button', { name: /查看复习计划/ }).click()
      await page.waitForURL('**/review')
      await page.getByRole('heading', { name: '当前复习计划' }).waitFor()
      await page.locator('.el-table__body-wrapper').waitFor({ state: 'visible' })
      await page.waitForTimeout(600)
      await page.screenshot({ path: path.join(SCREENSHOT_DIR, 'review.png') })

      await page
        .locator('.el-table__body-wrapper')
        .getByRole('button', { name: /^完成$/ })
        .first()
        .click()
      await page.getByText('复习任务已完成').waitFor()

      let completedTaskCount = 0
      for (let attempt = 0; attempt < 20; attempt += 1) {
        const planResponse = await api(page, '/api/v1/reviews/current')
        completedTaskCount = planResponse.json.data.completedTaskCount
        if (completedTaskCount >= 1) break
        await page.waitForTimeout(200)
      }
      assert.ok(completedTaskCount >= 1)
      await page.waitForTimeout(600)
      await page.screenshot({ path: path.join(SCREENSHOT_DIR, 'review-task-completed.png') })
    })

    await step('算法版本与结果页面', async () => {
      await page.goto(`${BASE_URL}/algorithms`, { waitUntil: 'domcontentloaded' })
      await page.getByRole('heading', { name: '当前算法' }).waitFor()
      await page.getByText('adaptive').first().waitFor()
      await page.waitForTimeout(400)
      await page.screenshot({ path: path.join(SCREENSHOT_DIR, 'algorithms.png') })

      await page.goto(`${BASE_URL}/algorithms/results`, {
        waitUntil: 'domcontentloaded',
      })
      await page.getByRole('heading', { name: '算法结果列表' }).waitFor()
      await page.getByText(/共\s+70\s+条/).first().waitFor()
      await page.waitForTimeout(400)
      await page.screenshot({ path: path.join(SCREENSHOT_DIR, 'algorithm-results.png') })
    })

    await step('词库列表与单词详情', async () => {
      await page.goto(`${BASE_URL}/words`, { waitUntil: 'domcontentloaded' })
      await page.getByRole('heading', { name: '单词列表' }).waitFor()
      await page.getByText('apple').first().waitFor()
      await page.waitForTimeout(400)
      await page.screenshot({ path: path.join(SCREENSHOT_DIR, 'words.png') })

      await page
        .locator('.el-table__body-wrapper')
        .getByRole('button', { name: '查看' })
        .first()
        .click()
      await page.waitForURL('**/words/**')
      await page.getByRole('heading', { name: '词义' }).waitFor()
      await page.locator('.word-spelling').waitFor()
      await page.screenshot({ path: path.join(SCREENSHOT_DIR, 'word-detail.png') })
    })

    await step('设置页面、设置保存与后端健康检查', async () => {
      await page.goto(`${BASE_URL}/settings`, { waitUntil: 'domcontentloaded' })
      await page.getByRole('heading', { name: '本地用户' }).waitFor()
      await page.getByText('本地 Demo 用户').first().waitFor()
      await page.getByText('服务正常').first().waitFor()
      await page.getByText('每次首次学习单词数').waitFor()

      const settingsInputs = page.locator('.settings-form .el-input-number input')
      await settingsInputs.nth(0).fill('12')
      await settingsInputs.nth(1).fill('12')
      await settingsInputs.nth(2).fill('24')
      await page.getByRole('button', { name: '保存设置' }).click()
      await page.getByText('设置已保存，下一次新建单元或复习计划生效').waitFor()

      await page.reload({ waitUntil: 'domcontentloaded' })
      await page.getByText('每次首次学习单词数').waitFor()
      assert.equal(await settingsInputs.nth(0).inputValue(), '12')
      assert.equal(await settingsInputs.nth(1).inputValue(), '12')
      assert.equal(await settingsInputs.nth(2).inputValue(), '24')

      await page.getByRole('button', { name: '恢复默认值' }).click()
      await page.getByRole('button', { name: '保存设置' }).click()
      await page.getByText('设置已保存，下一次新建单元或复习计划生效').waitFor()
      assert.equal(await settingsInputs.nth(0).inputValue(), '10')
      assert.equal(await settingsInputs.nth(1).inputValue(), '10')
      assert.equal(await settingsInputs.nth(2).inputValue(), '20')

      const healthResponse = await api(page, '/actuator/health')
      assert.equal(healthResponse.status, 200)
      assert.equal(healthResponse.json.status, 'UP')
      await page.waitForTimeout(400)
      await page.screenshot({ path: path.join(SCREENSHOT_DIR, 'settings.png') })
    })

    await step('完成后首页展示当前复习计划', async () => {
      await page.goto(`${BASE_URL}/`, { waitUntil: 'domcontentloaded' })
      await page.getByText('待复习').first().waitFor()
      await page.getByText('还没有进行中的学习单元').waitFor()
      await page.screenshot({ path: path.join(SCREENSHOT_DIR, 'home-after.png') })
    })

    assert.deepEqual(pageErrors, [], `浏览器运行时错误：${pageErrors.join(' | ')}`)
  } finally {
    await browser.close()
    console.log('\n端到端测试结果：')
    console.table(results)
  }
}

main().catch((error) => {
  console.error(error)
  process.exitCode = 1
})
