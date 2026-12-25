# -*- coding: utf-8 -*-
"""
极简 Markdown -> Word (.docx) 转换器（中文毕设文档专用）
支持：标题 #~####、无序/有序列表、表格、粗体/斜体、代码块、分隔线、普通段落
用法: python md2docx.py <input.md> <output.docx>
"""
import sys, re, os
from docx import Document
from docx.shared import Pt, RGBColor, Cm
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.oxml.ns import qn

def set_font(run, size=11, bold=False, italic=False, color=None, name_ea='宋体', name_ascii='Times New Roman'):
    run.font.size = Pt(size)
    run.bold = bold
    run.italic = italic
    if color:
        run.font.color.rgb = RGBColor(*color)
    run.font.name = name_ascii
    r = run._element.rPr.rFonts
    r.set(qn('w:eastAsia'), name_ea)

def add_runs_with_inline(p, text, size=11, base_bold=False, color=None):
    """解析 **bold** *italic* `code` 行内标记"""
    # 处理 **bold**
    pattern = re.compile(r'(\*\*.+?\*\*|\*.+?\*|`.+?`)')
    pos = 0
    for m in pattern.finditer(text):
        if m.start() > pos:
            r = p.add_run(text[pos:m.start()])
            set_font(r, size, base_bold, color=color)
        seg = m.group(0)
        if seg.startswith('**') and seg.endswith('**'):
            r = p.add_run(seg[2:-2]); set_font(r, size, True, color=color)
        elif seg.startswith('`') and seg.endswith('`'):
            r = p.add_run(seg[1:-1]); set_font(r, size, base_bold, color=(0xC7, 0x25, 0x4E), name_ascii='Consolas')
        else:
            r = p.add_run(seg[1:-1]); set_font(r, size, base_bold, True, color=color)
        pos = m.end()
    if pos < len(text):
        r = p.add_run(text[pos:]); set_font(r, size, base_bold, color=color)

def convert(md_path, docx_path):
    with open(md_path, 'r', encoding='utf-8') as f:
        lines = f.read().split('\n')

    doc = Document()
    # 页边距
    for sec in doc.sections:
        sec.left_margin = Cm(2.5); sec.right_margin = Cm(2.5)
        sec.top_margin = Cm(2.5); sec.bottom_margin = Cm(2.5)

    # 标题样式字体
    normal = doc.styles['Normal']
    normal.font.name = 'Times New Roman'
    normal.font.size = Pt(11)
    normal._element.rPr.rFonts.set(qn('w:eastAsia'), '宋体')

    i = 0
    n = len(lines)
    while i < n:
        line = lines[i].rstrip()
        stripped = line.strip()

        if not stripped:
            i += 1; continue

        # 分隔线
        if re.match(r'^[-*_]{3,}$', stripped):
            i += 1; continue

        # 代码块
        if stripped.startswith('```'):
            i += 1
            code_lines = []
            while i < n and not lines[i].strip().startswith('```'):
                code_lines.append(lines[i]); i += 1
            i += 1
            for cl in code_lines:
                p = doc.add_paragraph()
                p.paragraph_format.space_after = Pt(0)
                r = p.add_run(cl if cl else ' ')
                set_font(r, 9.5, name_ascii='Consolas', name_ea='宋体')
                p.paragraph_format.left_indent = Cm(0.5)
            continue

        # 标题
        m = re.match(r'^(#{1,4})\s+(.*)$', stripped)
        if m:
            level = len(m.group(1))
            text = m.group(2)
            p = doc.add_paragraph()
            if level == 1:
                p.alignment = WD_ALIGN_PARAGRAPH.CENTER
                add_runs_with_inline(p, text, size=16, base_bold=True, color=(0, 0, 0))
            elif level == 2:
                add_runs_with_inline(p, text, size=14, base_bold=True, color=(0, 0, 0))
            elif level == 3:
                add_runs_with_inline(p, text, size=12, base_bold=True, color=(0, 0, 0))
            else:
                add_runs_with_inline(p, text, size=11, base_bold=True, color=(0, 0, 0))
            i += 1; continue

        # 表格
        if stripped.startswith('|'):
            rows = []
            j = i
            while j < n and lines[j].strip().startswith('|'):
                cell_texts = [c.strip() for c in lines[j].strip().strip('|').split('|')]
                rows.append(cell_texts)
                j += 1
            if len(rows) >= 2:
                # 去掉分隔行 (---)
                body = [r for r in rows if not all(re.match(r'^:?-{2,}:?$', c) for c in r)]
                if body:
                    ncol = max(len(r) for r in body)
                    table = doc.add_table(rows=len(body), cols=ncol)
                    table.style = 'Table Grid'
                    table.alignment = WD_TABLE_ALIGNMENT.CENTER
                    for ri, r in enumerate(body):
                        for ci in range(ncol):
                            cell = table.cell(ri, ci)
                            cell.text = ''
                            p = cell.paragraphs[0]
                            val = r[ci] if ci < len(r) else ''
                            bold = (ri == 0)
                            add_runs_with_inline(p, val, size=10, base_bold=bold)
                    doc.add_paragraph()
            i = j; continue

        # 列表
        m = re.match(r'^(\s*)([-*]|\d+[.)])\s+(.*)$', line)
        if m:
            indent = len(m.group(1))
            marker = m.group(2)
            text = m.group(3)
            p = doc.add_paragraph()
            p.paragraph_format.space_after = Pt(2)
            p.paragraph_format.left_indent = Cm(0.5 + indent * 0.3)
            if re.match(r'\d+[.)]', marker):
                p.add_run(marker + ' ')
            else:
                p.add_run('• ')
            add_runs_with_inline(p, text, size=11)
            i += 1; continue

        # 普通段落
        p = doc.add_paragraph()
        p.paragraph_format.first_line_indent = Cm(0.74)  # 首行缩进两字符
        p.paragraph_format.space_after = Pt(4)
        p.paragraph_format.line_spacing = 1.4
        add_runs_with_inline(p, stripped, size=11)
        i += 1

    doc.save(docx_path)
    print('OK ->', docx_path, os.path.getsize(docx_path), 'bytes')

if __name__ == '__main__':
    convert(sys.argv[1], sys.argv[2])
