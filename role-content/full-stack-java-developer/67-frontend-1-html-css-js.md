# Topic: Front-End Basics

# Lesson

## TEXT Big picture
The customer never sees your service. What they see is a page: it loads quickly or slowly, can be used with the thumb or not, says clearly what went wrong or simply does nothing. A full-stack developer does not have to be a designer, but must know how a browser works. Three languages share the work: HTML says what something is, CSS what it looks like, JavaScript what happens. On top of these come TypeScript, communication with the server, security, accessibility, tools and speed. Frameworks such as Angular or React build on all of this. Whoever knows the basics learns each framework within weeks. Whoever only knows the framework is helpless as soon as something unexpected happens below it.

## TEXT Level 1: Basics
Think of a shop. HTML is the building with its rooms and signs: here is the entrance, there the till. CSS is the furnishing: colours, distances, light. JavaScript is the staff: they react when somebody comes in or asks something.

A shop without furnishing looks bare, but you can buy there. Without staff it still has shelves and signs. Without a building there is nothing. That is why you build in this order, and why a good page still makes sense when one of the upper layers is missing.

## TABLE Key terms
| Term | Meaning | Example |
| HTML | Content and meaning | Heading, button, form |
| CSS | Appearance | Colour, grid |
| JavaScript | Behaviour | React to a click |
| DOM | The page as a tree of objects | document.body |
| TypeScript | JavaScript with types | seat: Seat |
| Framework | Structure for large interfaces | Angular, React |
| Bundle | Files packed for the browser | main.js |

## CODE First example
All three languages in one file: choose seats and see the price. Save it as seats.html and open it in the browser.
```html
<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Choose seats</title>
  <style>
    fieldset { display: grid; grid-template-columns: repeat(4, 4rem); gap: .5rem; }
    label:has(:checked) { background: #1b5e20; color: white; }
  </style>
</head>
<body>
  <main>
    <h1>Metropolis, 20:00</h1>
    <form>
      <fieldset>
        <legend>Row 7</legend>
        <label><input type="checkbox" name="seat" value="7-1"> 1</label>
        <label><input type="checkbox" name="seat" value="7-2"> 2</label>
        <label><input type="checkbox" name="seat" value="7-3" disabled> 3</label>
        <label><input type="checkbox" name="seat" value="7-4"> 4</label>
      </fieldset>
      <p>Total: <output name="total">0.00</output> euros</p>
    </form>
  </main>
  <script type="module">
    const form = document.querySelector('form');
    form.addEventListener('change', () => {
      const seats = new FormData(form).getAll('seat');
      form.elements.total.value = (seats.length * 12.5).toFixed(2);
    });
  </script>
</body>
</html>
```

## STEPS Level 2: Working knowledge
What the browser does with an address:
1. It fetches the HTML and reads it from top to bottom, building the DOM.
2. It loads the CSS. Until this is there, it shows nothing.
3. It works out where everything is (layout) and draws it (paint).
4. It loads and runs JavaScript, which may change the DOM.
5. It waits for events: click, key, answer from the server.

How to build a page:
6. First the content with suitable HTML elements, without any styling.
7. Then the layout, beginning with the small screen.
8. Then behaviour, and only where HTML and CSS are not enough.
9. Try it with the keyboard, at 200 percent zoom, and with a slow network.

How to find errors, in the developer tools:
10. Console: messages and exceptions.
11. Network: which request, which status, how long?
12. Elements: which CSS rule applies, and which one is crossed out?
13. Sources: stop the program and look at values.

## DIAGRAM From the address to the picture
Address -> HTML : fetch
HTML -> DOM : read
CSS -> Layout : rules
DOM -> Layout : elements
Layout -> Picture : draw
JavaScript -> DOM : changes
Event -> JavaScript : click, answer

## TEXT Level 3: Advanced
Where is the page created? With client-side rendering, the server delivers an almost empty page, and JavaScript builds everything. This is fine for applications behind a login. With server-side rendering, the finished HTML arrives, so that something is visible sooner and search engines see everything. Afterwards the framework takes over the page (hydration). With static generation, the pages are already created during the build, which is the fastest way for content that seldom changes. Frameworks combine these ways per page.

One thread does almost everything: running JavaScript, layout and reacting to clicks. If a function calculates for 300 milliseconds, the page is frozen for that long. So divide long work, or move it to a web worker.

State is the hard part of interfaces. Many errors arise because the same fact is stored twice, and only one place is updated. Modern frameworks turn this round: there is one state, and the interface is calculated from it. You change the state and never the display directly.

New browser features do not need to be guessed at. Baseline tells you whether a feature works in all important browsers: newly available, or widely available after two and a half years.

## CODE Production example
The principle behind every framework in 30 lines: one state, one function that calculates the display, and changes only through one place.
```js
export function createStore(initial, render) {
  let state = Object.freeze({ ...initial });
  let planned = false;

  function update(change) {
    const next = Object.freeze({ ...state, ...change(state) });
    state = next;
    if (planned) return;                 // several changes, one display
    planned = true;
    queueMicrotask(() => {
      planned = false;
      render(state);
    });
  }

  render(state);
  return { update, get state() { return state; } };
}

// The rules of the shop: pure functions, testable without a browser
export const toggleSeat = seat => state => ({
  seats: state.seats.includes(seat)
    ? state.seats.filter(each => each !== seat)
    : state.seats.length < state.limit ? [...state.seats, seat] : state.seats,
});

export const totalCents = state => state.seats.length * state.priceCents;

// createStore({ seats: [], limit: 6, priceCents: 1250 }, state => { ... write into the DOM ... })
```

## TABLE This or that
| Situation | Use | Reason |
| Page with text and a form | HTML from the server | Fast, simple |
| Internal application with many screens | Angular, React or Vue | Structure |
| Shop, must be found | Server-side rendering | Visible quickly |
| Documentation | Static pages | Cheap, fast |
| A little behaviour in a server page | Plain JavaScript or htmx | No build needed |

## TEXT Level 4: Architect
Decide by the kind of page and the people, and not by fashion. A framework is a decision for five to ten years. What counts is: who knows it, how good are its updates, and how large is the smallest page?

Agree on the interface between front end and back end early on, as a contract from which types are generated. Then a renamed field is noticed when building.

Set limits as you would for a service: a size for the bundle, a time until the page can be used, and accessibility checked in the pipeline. Without limits, each page becomes a little slower every month.

## TEXT A design decision
A cinema wants a new ticket shop. Option one: pages completely from the server with a little JavaScript. Option two: a single-page application, rendered in the browser only. Option three: a framework with server-side rendering for the programme, and in the browser for choosing seats.

The programme must be found by search engines and appear quickly on phones. Choosing seats needs much interaction. The team knows Angular and chooses option three. If there had only been the programme, option one would have been cheaper.

## LIST Common mistakes
- Learning only the framework. Helpless with errors. Basics first.
- JavaScript for what HTML can do. More errors. Elements first.
- Only tried on a large screen. Unusable on phones. Small first.
- Checked in the browser only. Everybody can bypass it. Check on the server too.
- The same state in two places. Contradictions. One source.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What do the three languages do? | Meaning, appearance, behaviour |
| Working | What happens when a page loads? | DOM, CSS, layout, script |
| Advanced | Server-side or client-side rendering? | Speed, search, effort |
| Architect | How do you choose a framework? | People, updates, kind of page |

## LIST Remember
- HTML first, then CSS, then JavaScript.
- One thread for everything.
- One state, and the display follows from it.
- The browser checks for comfort, the server for safety.
- The developer tools answer most questions.

# Subtopic: HTML and CSS

# Lesson

## TEXT Big picture
HTML and CSS are considered easy, and yet they are the reason for many hours of trying things out until it fits. The reason is usually that somebody changes values without knowing the few rules behind them. There are not many: which element for which meaning, how large is a box, which rule wins, and who determines the position. This lesson gives you these rules as an overview. The three subtopics go deeper: semantic elements, the two layout systems flexbox and grid, and pages that work on every screen. For a Java developer, the comparison helps: CSS is a declarative language like SQL. You say what you want, and not how to get there.

## TEXT Level 1: Basics
Think of a newspaper. The editors deliver texts and say: this is a headline, this is a paragraph, this is a caption. The layout department has a list of rules: headlines are large and bold, captions small and grey.

If the look is to change, only the list is changed, and not the 40 articles. This only works if the editors really have written "headline", and not "large and bold". That is the whole idea of separating HTML and CSS.

## TABLE Key terms
| Term | Meaning | Example |
| Element | Building block with meaning | button, h1 |
| Attribute | Detail of an element | href, disabled |
| Selector | Which elements? | .card > h2 |
| Specificity | Which rule is stronger? | id before class |
| Box model | Content, padding, border, margin | Width of a box |
| Custom property | Variable in CSS | --brand |
| Cascade layer | Order of whole groups | @layer base |

## CODE First example
A card with colours in one place, and rules that can be overridden easily.
```css
@layer reset, base, components;          /* later layers win over earlier ones */

@layer reset {
  *, *::before, *::after { box-sizing: border-box; }   /* width includes padding and border */
  body { margin: 0; }
}

@layer base {
  :root {
    color-scheme: light dark;
    --brand: light-dark(#1b5e20, #a5d6a7);
    --space: 1rem;
  }
  body { font: 100%/1.5 system-ui, sans-serif; }
}

@layer components {
  .card {
    max-width: 24rem;
    padding: var(--space);
    border: 1px solid var(--brand);
    border-radius: .5rem;

    h2 { margin-block: 0 .5rem; color: var(--brand); }
    &:hover { box-shadow: 0 2px 8px rgb(0 0 0 / .2); }
  }
}
```

## STEPS Level 2: Working knowledge
How large is a box?
1. By default, width only means the content. Padding and border are added.
2. With box-sizing: border-box, width means everything up to the border. Almost every project sets this for all elements.
3. Vertical margins of neighbours in normal flow merge: 20 and 30 give 30, and not 50. In flexbox and grid, they do not.

Which rule wins? In this order:
4. !important before normal.
5. Later layer before earlier one. Rules without a layer win over all layers.
6. Specificity: ids, then classes and attributes, then elements.
7. If everything is equal: the last one.

Who inherits?
8. Font and colour are inherited. Margin, border and background are not.

How is something positioned?
9. Normal flow: one below the other, text next to each other.
10. Flexbox and grid for layouts.
11. position: relative as the reference, absolute out of the flow, sticky stays while scrolling, fixed at the window.

If something is not right: open the element in the developer tools. Crossed-out rules have lost, and "Computed" shows the result.

## DIAGRAM Which rule wins
All rules -> Important? : first comparison
Important? -> Layer : equal
Layer -> Specificity : equal
Specificity -> Order : equal
Order -> Value : last one wins

## TEXT Level 3: Advanced
Specificity is counted as three numbers. #menu .item a gives 1-1-1, .menu-link gives 0-1-0. No number of classes beats an id. So avoid ids in CSS, and keep selectors short. The function :where() counts as zero, which is ideal for defaults, whereas :is() and :has() count as much as their strongest argument.

Why does z-index: 9999 sometimes not work? It only applies within its stacking context. If a parent has opacity below 1, transform, or its own z-index with a position, a new one arises, and the child cannot get out. For dialogs and menus, the top layer solves this: the dialog element and the popover attribute are always above everything.

Absolute elements refer to the nearest positioned ancestor. If the position is somewhere unexpected, position: relative is usually missing on the parent.

New selectors save JavaScript. :has() styles a parent according to its content, for example a form row with an invalid field. Nesting has been part of the language since 2023, and for many projects Sass is therefore no longer necessary.

Units: rem for sizes that should grow with the font size chosen by the user, px for thin lines, percent and fr for layouts. Whoever sets font sizes in px ignores the browser setting of people who need larger text.

## CODE Production example
A dialog with nothing but HTML and CSS for opening, focus and closing: the browser does the difficult part.
```html
<button type="button" commandfor="cancel-dialog" command="show-modal">Cancel booking</button>

<dialog id="cancel-dialog" aria-labelledby="cancel-title">
  <form method="post" action="/bookings/4711/cancel">
    <h2 id="cancel-title">Cancel this booking?</h2>
    <p>You will get 25.00 euros back.</p>
    <div class="actions">
      <button type="button" commandfor="cancel-dialog" command="close" autofocus>Keep it</button>
      <button type="submit" class="danger">Cancel booking</button>
    </div>
  </form>
</dialog>

<style>
  dialog { border: 0; border-radius: .75rem; padding: 1.5rem; max-width: min(28rem, 90vw); }
  dialog::backdrop { background: rgb(0 0 0 / .5); }
  .actions { display: flex; gap: .75rem; justify-content: end; }
  :focus-visible { outline: 3px solid #1565c0; outline-offset: 2px; }
</style>
```

## TABLE Which subtopic answers which question
| Question | Subtopic | Keyword |
| Which element do I take? | Semantic HTML | Meaning |
| How do I arrange things next to each other? | Flexbox and grid | Axis, tracks |
| How does it fit on a phone? | Responsive design | Fluid, queries |
| Can everybody use it? | Web Accessibility | Keyboard, contrast |
| Why does it jump when loading? | Web Performance | Reserve space |

## TEXT Level 4: Architect
CSS is global by nature, and that is its greatest problem in large projects. Everybody is afraid of deleting something, so it only grows. Three ways limit the effect: styles per component (Angular does this by default), utility classes such as Tailwind, or strict naming. Choose one of them and stay with it.

Put colours, distances and font sizes into variables as design tokens, and let a linter refuse free values. This is how 40 shades of grey are avoided. A design system with finished components saves more time than any discussion about buttons.

## TEXT A design decision
Three teams build pages for the same shop, and everything looks a little different. Option one: a document with rules. Option two: a common library of components with tokens. Option three: one team builds all interfaces.

Nobody reads documents, and option three becomes a bottleneck. The teams choose option two, and begin with five components: button, field, message, dialog, card. A linter reports colours that are not from the library.

## LIST Common mistakes
- !important as a solution. The next one needs it as well. Layers.
- Ids in selectors. Hard to override. Classes.
- Fixed heights. Text overflows. min-height.
- Outline removed. Keyboard users are lost. focus-visible.
- Font size in px. Ignores the user. rem.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is the box model? | Four parts, border-box |
| Working | Which rule wins? | Layer, specificity, order |
| Advanced | Why does z-index not work? | Stacking context |
| Architect | How does CSS stay maintainable? | Tokens, components, limits |

## LIST Remember
- Meaning in HTML, looks in CSS.
- border-box for everything.
- Short selectors, few ids.
- The developer tools show who wins.
- The browser can already do dialogs and menus.

# Subtopic: HTML and CSS › Semantic HTML

# Lesson

## TEXT Big picture
You can build a whole page from div elements and make it look perfect. For a person who sees it and uses a mouse, there is no difference. For everybody else, there is: a screen reader finds no headings, the keyboard does not reach the "button", the search engine does not know what matters, and the password manager does not recognise the login. Semantic HTML means choosing the element whose meaning fits. This costs nothing, and often even saves code, because the browser brings the behaviour along. This lesson shows the elements that matter in practice: structure of a page, buttons and links, forms, tables. And it shows how to recognise that somebody has built with the wrong ones.

## TEXT Level 1: Basics
Think of a railway station. A sign says "Exit", a staircase has a handrail, a ticket machine has a slot where you expect one. You find your way even in a foreign city, because everything has its usual form.

Now imagine that all doors are painted on the wall, and only some of them open if you push at the right place. It looks the same. But whoever feels their way along the wall with their hand finds nothing. A div with a click handler is such a painted door.

## TABLE Key terms
| Element | Meaning | Example |
| header, footer | Head and foot | Logo, imprint |
| nav | Main navigation | Menu |
| main | The actual content, once | Booking |
| article | Makes sense on its own | Film in a list |
| section | Part with a heading | Prices |
| button | Triggers something here | Book |
| a | Leads somewhere | To the film |
| label | Name of a field | Email |

## CODE First example
A page for one film. Read only the names of the elements: the structure is already clear.
```html
<header>
  <a href="/">Cinema Metropolis</a>
  <nav aria-label="Main">
    <ul>
      <li><a href="/programme" aria-current="page">Programme</a></li>
      <li><a href="/bookings">My bookings</a></li>
    </ul>
  </nav>
</header>

<main>
  <article>
    <h1>Metropolis</h1>
    <p>Germany 1927, <time datetime="PT2H33M">153 minutes</time></p>

    <section aria-labelledby="times">
      <h2 id="times">Times</h2>
      <ul>
        <li><a href="/shows/81"><time datetime="2026-12-30T20:00">Today, 20:00</time></a></li>
      </ul>
    </section>

    <button type="button" aria-pressed="false">Remember</button>
  </article>
</main>

<footer><small>Cinema Metropolis</small></footer>
```

## STEPS Level 2: Working knowledge
Structure:
1. One h1 per page, then h2, h3 without leaving out a level. Choose by structure, never by size. The size is a matter for CSS.
2. main exactly once. nav for important navigation, with a name if there are several.
3. div and span are for styling only, if no other element fits.

Button or link?
4. Does the address change? Link with href. It can then be opened in a new tab.
5. Does something happen here? button. Always state the type: without it, a button in a form submits the form.

Forms:
6. Every field has a label with for, or it encloses the field. A placeholder is no replacement, as it disappears when typing.
7. The right type: email, tel, date, number. Phones then show the right keyboard.
8. autocomplete, for example email, name, one-time-code. This saves typing and helps password managers.
9. Related fields in a fieldset with legend, above all with radio buttons.
10. required, min, maxlength for a first check. The server checks again.

Tables:
11. For data, never for layouts. With caption and th with scope.

Check: switch off the CSS. Is the page still understandable from top to bottom?

## DIAGRAM Which element fits
Element -> New address? : clickable
New address? -> Link : yes
New address? -> button : no
Element -> Understandable alone? : content
Understandable alone? -> article : yes
Understandable alone? -> section : no, has a heading
Element -> div : only for styling

## TEXT Level 3: Advanced
From the DOM, the browser builds a second tree for assistive technology, the accessibility tree. In it, each element has a role, a name and a state. A button has the role "button", its name is its text. A div has none of these. In the developer tools, you can look at this tree under "Accessibility".

You can add roles by hand with ARIA. But role="button" only changes what is announced. Focus, Enter key, space bar and the state "disabled" you have to program yourself. The first rule of ARIA is therefore: do not use it if there is an element.

The browser repairs wrong HTML without a message, and differently than expected. A div within a p closes the paragraph. A tr directly in a div disappears. If the DOM does not look like your source text, this is usually the reason, and with server-side rendering, it leads to errors when the framework takes over.

Newer elements replace libraries: details for expandable areas (with the same name attribute, only one is open), dialog for windows, popover for menus and hints, datalist for suggestions, and the search element for the search area.

Search engines use headings, links and structured data. JSON-LD with the type Event or Movie makes times visible directly in the search result.

## CODE Production example
A form with a correct error message: linked with the field, announced, and not only recognisable by its colour.
```html
<form method="post" action="/bookings" novalidate>
  <div role="alert">
    <h2>There is 1 problem</h2>
    <ul><li><a href="#email">Enter an email address such as ada@example.org</a></li></ul>
  </div>

  <label for="email">Email</label>
  <p id="email-hint">We send the tickets to this address.</p>
  <p id="email-error" class="error">Error: enter an email address such as ada@example.org</p>
  <input id="email" name="email" type="email" autocomplete="email" required
         value="ada.example.org" aria-invalid="true" aria-describedby="email-hint email-error">

  <fieldset>
    <legend>How do you want to receive the tickets?</legend>
    <label><input type="radio" name="delivery" value="email" checked> By email</label>
    <label><input type="radio" name="delivery" value="counter"> At the counter</label>
  </fieldset>

  <button type="submit">Book for 25.00 euros</button>
</form>
```

## TABLE This or that
| Situation | Use | Reason |
| Leads to another page | a with href | New tab, history |
| Saves, opens, deletes | button | Keyboard included |
| Entry in a list of films | article in li | Counted and named |
| Question with several answers | fieldset, legend | Question is read out |
| Highlight only visually | span with class | No false meaning |

## TEXT Level 4: Architect
Build the right elements into the components of your library. If the common button is a real one, 300 places are correct without anybody having to think about it. If it is a div, 300 are wrong.

Check automatically. A linter for templates finds missing labels and clickable divs while typing, and axe in the pipeline finds more. Tests that search by role and name (as Testing Library and Playwright do) only succeed if the semantics are right. This makes every test a check of accessibility too.

## TEXT A design decision
The shop needs a selection of the ticket type with pictures. Option one: a selection built from divs with JavaScript. Option two: the select element. Option three: radio buttons, whose labels are styled as cards.

The select element cannot show pictures reliably in all browsers. Option one needs keyboard control, focus and roles, all of it self-made. The team chooses option three: arrow keys, form values and announcements come from the browser, and the appearance is freely selectable.

## LIST Common mistakes
- div with a click. Not reachable by keyboard. button.
- Heading chosen by size. Structure broken. CSS.
- Placeholder instead of a label. Disappears. label.
- button without a type. Submits the form. type.
- Link with href="#". Jumps upwards. button.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | Button or link? | Action or address |
| Working | What belongs to a good form? | Label, type, error linked |
| Advanced | What does role="button" lack? | Focus, keys, state |
| Architect | How do you ensure it? | Components, linter, tests |

## LIST Remember
- Meaning first, looks later.
- Every field has a label.
- Elements bring behaviour with them.
- No ARIA is better than wrong ARIA.
- Test: is it readable without CSS?

# Questions

## MULTIPLE_CHOICE EASY
A form contains `<button>Show password</button>`. When it is clicked, the page reloads. Why?
OPTIONS:
( ) The button needs an `href`
(*) Without a `type`, a button in a form has the type `submit`
( ) Buttons always reload the page
( ) The form lacks the attribute `method`
ANSWER: The default is `type="submit"`, so the click sends the form.
WHY: Write `<button type="button">` for everything that is not meant to submit. Without a `method`, the form is sent with GET, and the fields end up in the address, including the password. That is why this small mistake can also be a security problem.

## THEORY MEDIUM
When do you use `article`, when `section`, and when `div`?
ANSWER: `article` for something that makes sense on its own and could be taken out: a film in a list, a comment, a news item. `section` for a thematic part of a page that has its own heading, such as "Prices" or "Times". `div` if you only need a box for styling or for JavaScript.
WHY: A test: can you give the part a sensible heading? If not, it is a `div`. A `section` only becomes a landmark for screen readers if it has a name, for example through `aria-labelledby`. Too many named areas are as unhelpful as none, because then nobody finds the important ones.

## THEORY MEDIUM
Why is a `placeholder` not a replacement for a `label`?
ANSWER: The placeholder disappears as soon as something is typed. Then nobody can see any more what the field is for, for example when checking before submitting. In addition, a click on a label puts the cursor into the field and enlarges the target, which a placeholder does not do.
WHY: The grey colour of placeholders often also has too little contrast, and some people think the field is already filled in. Use the placeholder at most for an example, and place important notes permanently below the label, linked with `aria-describedby`.

## CODE_OUTPUT HARD
Which elements does the browser create in the DOM from this HTML?
```html
<p>Hello<div>World</div></p>
```
ANSWER: Three siblings: `<p>Hello</p>`, `<div>World</div>` and an empty `<p></p>`.
WHY: A paragraph must only contain text and inline elements. When the browser reads `<div>`, it closes the open `<p>`. The `</p>` that is then left over has no start and becomes an empty paragraph. There is no error message. With server-side rendering, frameworks report "hydration mismatch" in this case, since their tree looks different from that of the browser. The solution is to use a `div` on the outside.

## CODING MEDIUM
Write the HTML for a small table with ticket prices (adult 12.50, child 8.00; in 3D 3.00 more in each case), so that a screen reader can read out the matching row and column headings for every price.
ANSWER: `caption` as the title, `thead` and `tbody`, and `th` with `scope="col"` or `scope="row"` for the headings.
WHY: When moving to the cell "11.00", a screen reader then says "Child, 3D, 11.00". With `td` everywhere, it would only say the number. Units belong in the title or the headings, so that the cells remain short.
EXAMPLE:
```html
<table>
  <caption>Ticket prices in euros</caption>
  <thead>
    <tr><th scope="col">Ticket</th><th scope="col">2D</th><th scope="col">3D</th></tr>
  </thead>
  <tbody>
    <tr><th scope="row">Adult</th><td>12.50</td><td>15.50</td></tr>
    <tr><th scope="row">Child</th><td>8.00</td><td>11.00</td></tr>
  </tbody>
</table>
```

## MULTIPLE_CHOICE MEDIUM
A colleague writes `<div role="button" onclick="book()">Book</div>`. What is still missing compared with a real `button`?
OPTIONS:
( ) Nothing, the role makes it a full button
( ) Only the appearance
( ) Only the entry in the accessibility tree
(*) Focus with the Tab key, triggering with Enter and space bar, and the state `disabled`
ANSWER: `role` only changes what assistive technology announces. The behaviour has to be programmed: `tabindex="0"`, handling of keys, `aria-disabled`.
WHY: It is particularly unpleasant that a screen reader now promises a button that cannot be operated by keyboard. `<button type="button">` contains all of this and is shorter. The appearance can be removed completely with CSS (`all: unset`, then add a visible focus again).

## SCENARIO MEDIUM
You take over a booking page that consists only of `div` and `span` with click handlers. It works, but customers complain that they cannot use it with the keyboard. There is no time for a rebuild. In which order do you proceed?
ANSWER: Begin where it helps most, and keep the classes, so that the appearance remains.
- Try it out: go through the purchase using only the keyboard, and note where you get stuck. Run axe as a second list.
- Everything clickable: replace `div` with `button type="button"` or `a href`. A small CSS class resets the default appearance.
- Forms: give every field a `label`, link error messages, and use a real `form`, so that Enter works.
- Structure: `main`, `nav`, a sensible order of headings. This changes hardly anything visually.
- Make the focus visible, since it has probably been removed.
- Secure it: a test that carries out the purchase by keyboard, and a linter rule against click handlers on `div`.
- Move the corrected elements into common components, so that new pages are right from the beginning.
WHY: Exchanging elements is almost always possible step by step. Adding ARIA to the existing `div`s would be more work, and would still be worse.

# Subtopic: HTML and CSS › Flexbox and grid

# Lesson

## TEXT Big picture
For a long time, layouts on the web were a collection of tricks: tables, floating elements, calculated margins. Today there are two systems made for it. Flexbox arranges things along one line and distributes the remaining space. Grid divides an area into rows and columns, and places things in it. Together they solve almost every layout in a few lines, including those that used to be considered difficult, such as centring vertically. This lesson shows the rules according to which both distribute space, since most surprises come from not knowing these: why does a column become wider than intended, why does text not get cut off, why is one card higher than the others?

## TEXT Level 1: Basics
Flexbox is like books on a shelf. They stand in a row. You decide whether they are pushed to the left, or evenly distributed, and which one may become wider if there is space left. If the shelf is full, the next row begins.

Grid is like a chessboard. First you determine rows and columns, then you place things on the squares. One thing may also cover several squares. The board exists even where nothing is standing on it.

## TABLE Key terms
| Term | Meaning | Example |
| Main axis | Direction of the row | From left to right |
| Cross axis | At right angles to it | From top to bottom |
| flex-grow | Share of the remaining space | 1 |
| flex-shrink | How strongly it gives way | 0: never |
| Track | A row or a column | 200px 1fr |
| gap | Distance between, not outside | 1rem |
| minmax | Smallest and largest size | minmax(12rem, 1fr) |

## CODE First example
The three layouts you need most: bar, centring, cards.
```css
/* Bar: logo on the left, the rest on the right */
.bar { display: flex; align-items: center; gap: 1rem; }
.bar .account { margin-inline-start: auto; }      /* takes all the free space */

/* Centring in both directions */
.empty-state { display: grid; place-items: center; min-height: 60vh; }

/* Cards: as many per row as fit, all of the same width, without a media query */
.films {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(min(14rem, 100%), 1fr));
  gap: 1rem;
}
```

## STEPS Level 2: Working knowledge
Which one?
1. Does the content determine the size, in one direction? Flexbox: buttons, menus, tags.
2. Does the layout determine the size, in two directions? Grid: page, form, cards.
3. Both can be nested: a grid for the page, flexbox in the cards.

Flexbox:
4. justify-content along the axis, align-items across it. With flex-direction: column, the two exchange their direction.
5. flex: 1 shares the space equally. flex: none keeps the size. flex-wrap: wrap permits several rows.
6. margin-inline-start: auto pushes one element to the end.

Grid:
7. Describe columns: grid-template-columns: 16rem 1fr.
8. Name areas with grid-template-areas. This reads like a drawing.
9. An element across several columns: grid-column: span 2, or from the first to the last line: 1 / -1.

For both:
10. gap instead of margins.
11. Seeing helps: in the developer tools, click on "grid" or "flex" next to the element, and the lines are displayed.

## DIAGRAM Flexbox or grid
Layout -> Rows and columns? : first question
Rows and columns? -> Grid : yes
Rows and columns? -> Several lines? : no, one direction
Several lines? -> Flexbox with wrap : yes
Several lines? -> Flexbox : no
Grid -> Flexbox : inside the cells

## TEXT Level 3: Advanced
How flexbox calculates: first each element gets its basis (flex-basis, otherwise width or content). Then the remaining space is worked out. If something is left, it is distributed according to flex-grow. If something is missing, it is taken away according to flex-shrink multiplied by the basis, so that large elements give up more.

flex: 1 means 1 1 0%. The basis is zero, so all are the same width. flex: auto means 1 1 auto: the basis is the content, and only the rest is shared equally, so long texts become wider.

The most frequent surprise: a flex element does not become smaller than its content, because min-width is auto. A long address or a table then bursts the layout, and text-overflow: ellipsis does not work. Remedy: min-width: 0. The same applies in the grid to 1fr, which means minmax(auto, 1fr). Remedy: minmax(0, 1fr).

auto-fill and auto-fit only differ when there are few elements. auto-fill keeps empty columns, auto-fit lets the existing elements become wider.

Subgrid takes over the lines of the parent. This way, titles, texts and buttons of neighbouring cards are at the same height, even with texts of different lengths.

The visual order can be changed with order or by placing. The keyboard and the screen reader still follow the HTML. So only change it if the sequence remains sensible.

## CODE Production example
A page and its cards: areas that change with the width, and buttons of all cards at the same height through subgrid.
```css
.page {
  display: grid;
  grid-template: "head" auto "main" 1fr "side" auto "foot" auto / minmax(0, 1fr);
  min-height: 100dvh;
  gap: 1rem;
}
@media (min-width: 60rem) {
  .page {
    grid-template:
      "head head" auto
      "main side" 1fr
      "foot foot" auto / minmax(0, 1fr) 18rem;
  }
}
.page > header { grid-area: head; }
.page > main   { grid-area: main; }
.page > aside  { grid-area: side; }
.page > footer { grid-area: foot; }

.films { display: grid; gap: 1rem; grid-template-columns: repeat(auto-fill, minmax(min(14rem, 100%), 1fr)); }
.film {
  display: grid;
  grid-row: span 3;                     /* title, text, button */
  grid-template-rows: subgrid;          /* the same heights as in the neighbouring card */
  gap: .5rem;
  overflow-wrap: anywhere;              /* long words may break */
}
```

## TABLE This or that
| Situation | Use | Reason |
| Menu, toolbar | Flexbox | One line, sizes by content |
| Whole page | Grid with areas | Readable like a drawing |
| Cards of equal width | Grid, auto-fill | Without media queries |
| Tags of varying length | Flexbox with wrap | Flows like text |
| Data in columns | table | It is data |

## TEXT Level 4: Architect
Offer the five or six layouts that are really needed as finished components: page, stack, bar, cards, form. Then nobody has to know all the properties, and distances are the same everywhere.

Components should not determine their own outer distances. Margins belong to the parent, through gap. Otherwise a component fits in one place and disturbs in another.

Let the content breathe: test each component with a very short and a very long text, and with German translations, which are often a third longer.

## TEXT A design decision
Film cards should have buttons at the same height, although the descriptions are of different lengths. Option one: a fixed height. Option two: flexbox in the card, with the button pushed to the bottom. Option three: subgrid.

A fixed height cuts off text at large font sizes. Option two aligns the buttons, but not the beginning of the texts below titles of different lengths. The team chooses option three, since titles should also align. It works in all current browsers. If older ones had been required, option two would have been sufficient.

## LIST Common mistakes
- Text bursts the row. min-width is auto. min-width: 0.
- Margins between elements. Left over at the edge. gap.
- Percent for columns. Do not fit with gap. fr.
- Order changed by CSS. Keyboard jumps. HTML order.
- Fixed heights. Text cut off. Let it grow.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | How do you centre something? | place-items, flexbox |
| Working | How do cards wrap by themselves? | auto-fill, minmax |
| Advanced | Why does an element not shrink? | min-width auto |
| Architect | How do layouts stay uniform? | Components, gap by the parent |

## LIST Remember
- One direction flexbox, two directions grid.
- Content decides or layout decides.
- gap instead of margins.
- min-width: 0 when something bursts.
- HTML order is reading order.

# Questions

## CODE_OUTPUT HARD
How wide are A and B? The container is 600 pixels wide and has no gap.
```css
.row { display: flex; width: 600px; }
.a   { flex: 1 1 100px; }
.b   { flex: 2 1 200px; }
```
ANSWER: A is 200 pixels wide, B is 400 pixels wide.
WHY: The bases together are 300, so 300 pixels are left. They are divided 1 to 2: A gets 100 more, B gets 200 more. It is only the **remaining** space that is divided according to `flex-grow`, and not the whole width. If the bases were 0 (`flex: 1` and `flex: 2`), the result here would also be 200 and 400. With equal bases of 100, however, it would be about 233 and 367.

## MULTIPLE_CHOICE HARD
In a flex row, a film title should be cut off with three dots. `overflow: hidden; white-space: nowrap; text-overflow: ellipsis` is set on a `span` inside the flex element, but the row becomes wider instead. What is missing?
OPTIONS:
( ) `flex-wrap: wrap` on the container
( ) `width: 100%` on the title
(*) `min-width: 0` on the flex element that contains the title
( ) `display: inline` on the flex element
ANSWER: By default, a flex element does not become narrower than its content (`min-width: auto`). Only with `min-width: 0` may it shrink, and then there is something to cut off.
WHY: The `span` additionally needs `display: block`, because `overflow` has no effect on inline elements. If the flex element itself has `overflow: hidden`, the automatic minimum size is also cancelled. In the grid, the same problem exists with `1fr`, and the remedy is `minmax(0, 1fr)`.

## CODING MEDIUM
Write CSS for a list of film cards: each at least 15 rem wide, as many next to each other as fit, all of the same width, distance 1 rem. On a phone narrower than 15 rem, nothing may stick out. No media queries.
ANSWER: A grid with `repeat(auto-fill, minmax(min(15rem, 100%), 1fr))`.
WHY: `minmax(15rem, 1fr)` gives each column at least 15 rem and shares the rest equally. The inner `min(15rem, 100%)` ensures that the minimum width is never larger than the container. `auto-fill` keeps the width if there are only two films. With `auto-fit`, they would be stretched over the full width.
EXAMPLE:
```css
.films {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(min(15rem, 100%), 1fr));
  gap: 1rem;
  margin: 0;
  padding: 0;
  list-style: none;
}
```

# Subtopic: HTML and CSS › Responsive design

# Lesson

## TEXT Big picture
More than half of all page views come from phones. The same address is also opened on a laptop, on a television, in half a window next to a spreadsheet, and at 200 percent zoom by somebody who cannot see well. You cannot build a version for each of them. Responsive design means that one page adapts by itself. The most important idea is a surprising one: good pages need few media queries, because sizes are chosen so that they are fluid from the start. This lesson shows fluid sizes, media queries and container queries, images in the right resolution, and how to test on real conditions instead of three device names.

## TEXT Level 1: Basics
Think of water. In a glass it takes the form of the glass, in a bowl that of the bowl. Nobody makes special water for it. A page that is fluid behaves in the same way.

Sometimes, however, a new arrangement is needed: a table for ten people does not fit into a small kitchen, however hard you push. Then you rearrange. This is the job of the breakpoint. First fluid, then rearrange, and only where it is really needed.

## TABLE Key terms
| Term | Meaning | Example |
| Viewport | Visible area | 390 by 844 |
| Breakpoint | Width from which it is rearranged | 48rem |
| Media query | Rule depending on the device | min-width |
| Container query | Rule depending on the space available | @container |
| clamp | Value with lower and upper limit | clamp(1rem, 2vw, 2rem) |
| srcset | Several sizes of an image | 400w, 800w |
| dvh | Really visible height | 100dvh |

## CODE First example
Fluid sizes without a single media query.
```css
:root {
  --step: clamp(1rem, 0.5rem + 2vw, 2rem);         /* grows with the window, within limits */
}
main {
  width: min(100% - 2rem, 70rem);                  /* margin on phones, limit on large screens */
  margin-inline: auto;
}
h1  { font-size: clamp(1.75rem, 1.2rem + 2.5vw, 3rem); }
p   { max-width: 65ch; }                           /* readable length of lines */
img, video { max-width: 100%; height: auto; }
section { padding-block: var(--step); }
```

## STEPS Level 2: Working knowledge
Procedure:
1. meta viewport in the head, without maximum-scale. Zooming must remain possible.
2. Write the styles for the narrow screen first.
3. Slowly pull the window wider. Where it begins to look bad, set a breakpoint. The content determines it, and not a device.
4. State breakpoints in rem, so that they also react to a larger font.

Media queries for more than widths:
5. prefers-color-scheme: dark or light.
6. prefers-reduced-motion: switch off animations, as they make some people dizzy.
7. hover and pointer: does the device have a mouse? Never hide something important behind hovering.

Images:
8. srcset with several widths and sizes with the space taken up. The browser chooses.
9. Always state width and height, so that nothing jumps.
10. picture, if a different section or format is needed.

Fingers:
11. Targets at least 24 by 24 pixels, better 44 to 48.

Test:
12. 320 pixels wide without scrolling sideways, 200 percent zoom, landscape format, and at least one real phone.

## DIAGRAM From fluid to rearranged
Content -> Fluid sizes : first
Fluid sizes -> Enough? : pull the window
Enough? -> Finished : yes
Enough? -> Depends on window? : no
Depends on window? -> Media query : yes
Depends on window? -> Container query : no, on the place

## TEXT Level 3: Advanced
A media query asks about the window. But a card in the sidebar has little space, even on a large screen. Container queries ask about the parent instead: container-type: inline-size on the parent, @container (min-width: 30rem) in the card. The card then works everywhere, without knowing where it is. Units such as cqi are relative to the container. Rule of thumb: page layout with media queries, components with container queries.

100vh is too high on phones, since the address bar is not included. 100dvh follows the visible height, 100svh is the smallest one and does not jump.

How does the browser choose an image? It calculates: the width from sizes times the pixel density of the display, and takes the next larger one from srcset. Without sizes, it assumes the full window width, and loads images that are too large. In combination with loading="lazy", sizes="auto" can take over the calculation, though not yet in all browsers.

On iPhones, Safari zooms into input fields with a font smaller than 16 pixels. Whoever forbids zooming for this reason harms people. The right solution is a font size of 1rem.

Large tables: allow the table to scroll sideways in its own area (overflow-x: auto, with tabindex 0 and a name), or display each row as a card. Leaving out columns is usually the wrong way, since people on phones need the same information.

## CODE Production example
A film card that adapts to its place, with an image in the right size, and with consideration for people who avoid motion.
```html
<li class="slot">
  <article class="film">
    <img src="/img/metropolis-400.jpg" width="400" height="600" alt="Poster: a robot in front of a city"
         srcset="/img/metropolis-200.jpg 200w, /img/metropolis-400.jpg 400w, /img/metropolis-800.jpg 800w"
         sizes="(min-width: 60rem) 12rem, 40vw" loading="lazy">
    <div>
      <h2>Metropolis</h2>
      <p>Tonight at 20:00, original version with subtitles.</p>
    </div>
  </article>
</li>

<style>
  .slot { container-type: inline-size; }
  .film { display: grid; gap: 1rem; transition: translate .2s; }
  .film img { width: 100%; height: auto; }

  @container (min-width: 26rem) {                   /* enough space: image next to the text */
    .film { grid-template-columns: 10rem 1fr; }
  }
  @media (hover: hover) {
    .film:hover { translate: 0 -2px; }
  }
  @media (prefers-reduced-motion: reduce) {
    .film { transition: none; }
  }
</style>
```

## TABLE This or that
| Situation | Use | Reason |
| Font and distances | clamp | Fluid, limited |
| Page: one or two columns | Media query | Depends on the window |
| Card in different places | Container query | Depends on the place |
| Same image, several sizes | srcset, sizes | Browser chooses |
| Different section on phones | picture | You choose |

## TEXT Level 4: Architect
One page for all, or a page of its own for phones? Separate ones mean double work, and they drift apart. Only with very different tasks, for example a scanner at the entrance, is a separate one worthwhile.

Look at your own figures before you decide: which widths and devices do your customers use? For an internal application, the answer is perhaps "laptops, but next to a second window".

Put breakpoints in one place, few of them, and have pictures of the most important pages taken automatically at three widths in the pipeline.

## TEXT A design decision
The booking overview is a table with nine columns, unusable on the phone. Option one: scroll sideways. Option two: show only three columns on phones. Option three: each booking as a card below a certain width.

Customers look for one booking and its status on the phone, and compare hardly anything. The team chooses option three, with the most important data at the top. For the accounting department, which compares columns, option one remains, since there cards would be a step backwards.

## LIST Common mistakes
- Breakpoints by device names. New devices do not fit. By content.
- Fixed widths in pixels. Scrolling sideways. max-width.
- Zooming forbidden. Unreadable for some. Allow it.
- Only a large image. Slow on phones. srcset.
- Information only when hovering. Invisible to fingers. Always visible.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What does mobile first mean? | Small first, extend |
| Working | How do you deliver images? | srcset, sizes, dimensions |
| Advanced | Media or container query? | Window or place |
| Architect | One page or two? | Tasks, effort, figures |

## LIST Remember
- Fluid first, breakpoints second.
- The content determines the breakpoint.
- Components ask their container.
- Never forbid zooming.
- Test at 320 pixels and with a real phone.

# Questions

## CODE_OUTPUT MEDIUM
How large is the font at a window width of 400, 1000 and 2000 pixels? The root font size is 16 pixels.
```css
h2 { font-size: clamp(1rem, 0.5rem + 2vw, 2rem); }
```
ANSWER: 16, 28 and 32 pixels.
WHY: The middle value is 8 pixels plus 2 percent of the width. At 400: 8 + 8 = 16, exactly the lower limit. At 1000: 8 + 20 = 28. At 2000: 8 + 40 = 48, which is limited to 32. The part in `rem` is important: with a value consisting only of `vw`, the text would hardly grow when zooming, since the window width shrinks at the same time.

## MULTIPLE_CHOICE MEDIUM
A film card is shown in the wide main area and in the narrow sidebar. On the same large screen, it should be laid out differently in the two places. What fits best?
OPTIONS:
( ) Media queries with two breakpoints
(*) A container query: the card asks about the width of its container
( ) JavaScript that measures the window width
( ) Two different components
ANSWER: The window is the same width in both cases, so a media query cannot distinguish them. `@container (min-width: 26rem)` reacts to the space that is actually available.
WHY: This requires `container-type: inline-size` on an ancestor of the card. The container itself cannot be styled by its own query, only its descendants. This is why a wrapper element is often necessary.

## SCENARIO MEDIUM
On phones, a page can be scrolled a little to the side, and there is a white strip on the right. How do you find the cause, and what are the usual remedies?
ANSWER: One element is wider than the window.
- Find it: in the developer tools, set the width to 320 pixels. In the console, list everything that sticks out: `[...document.querySelectorAll('*')].filter(e => e.getBoundingClientRect().right > innerWidth)`. Or temporarily set `* { outline: 1px solid red }`.
- Fixed width: `width: 600px` becomes `width: min(600px, 100%)`.
- Image or video without `max-width: 100%`.
- `width: 100vw`: contains the vertical scroll bar on the desktop, so use `100%`.
- Long word or address: `overflow-wrap: anywhere`.
- Flex or grid element with the automatic minimum size: `min-width: 0` or `minmax(0, 1fr)`.
- Table or code block: scroll in its own area with `overflow-x: auto`.
- Do not simply hide it with `overflow-x: hidden` on the `body`, as then content is cut off, and `position: sticky` may stop working.
- Test that it stays this way: an automatic test at 320 pixels that compares `scrollWidth` with `clientWidth`.
WHY: Without horizontal scrolling at 320 pixels is also a requirement of WCAG (1.4.10, Reflow), since a large screen at 400 percent zoom is just as narrow.

# Subtopic: JavaScript essentials

# Lesson

## TEXT Big picture
JavaScript looks like Java and thinks differently. That is precisely what makes it treacherous for Java developers: the curly brackets are familiar, but functions are values, types are checked only while the program is running, objects need no class, and there is one thread that never waits. This lesson gives an overview of what is different and of the language as it is used today. The three subtopics deal with the areas where most errors arise: scope and this, asynchronous code, and the work with the page itself. Whoever knows these three understands what every framework does behind the scenes.

## TEXT Level 1: Basics
Think of moving from a strict office to a workshop. In the office there is a form for everything, and somebody checks it before anything happens. That is Java. In the workshop, you simply take what you need and begin. That is quicker, but nobody warns you if you have picked up the wrong tool.

And there is only one craftsperson. They never stand next to the glue and wait. They start something, set an alarm clock, and work on something else in the meantime.

## TABLE Key terms
| Term | Meaning | Compared with Java |
| const, let | Fixed or changeable variable | final, var |
| undefined, null | Not set, deliberately empty | Only null |
| Truthy, falsy | Counts as true or false | Only boolean |
| Arrow function | Short function | Lambda |
| Destructuring | Take out parts | Record pattern |
| Spread | Unpack, copy | No counterpart |
| Module | File with import and export | Package, class |

## CODE First example
The most important things of today's language in one small program. Start it with node, or in the console of the browser.
```js
const bookings = [
  { id: 1, film: 'Metropolis', seats: ['7-1', '7-2'], paid: true },
  { id: 2, film: 'Alien', seats: ['3-4'], paid: false, note: { text: 'window' } },
  { id: 3, film: 'Metropolis', seats: [], paid: true },
];

const paid = bookings.filter(({ paid }) => paid).map(({ film, seats }) => `${film}: ${seats.length}`);
console.log(paid);                                    // [ 'Metropolis: 2', 'Metropolis: 0' ]

const byFilm = Object.groupBy(bookings, booking => booking.film);
console.log(Object.keys(byFilm));                     // [ 'Metropolis', 'Alien' ]

console.log(bookings[0].note?.text ?? 'no note');     // no note
const changed = { ...bookings[1], paid: true };       // a copy with one change
console.log(bookings[1].paid, changed.paid);          // false true

console.log([10, 9, 1].toSorted());                   // [ 1, 10, 9 ]   compared as text!
console.log([10, 9, 1].toSorted((a, b) => a - b));    // [ 1, 9, 10 ]
```

## STEPS Level 2: Working knowledge
Rules that prevent most errors:
1. const as the default, let if necessary, var never.
2. Compare with === and !==. The double form converts types first.
3. ?? instead of || for default values, since 0 and an empty text would otherwise count as missing.
4. ?. if something may be missing on the way.

Data:
5. Arrays: map, filter, find, some, reduce. toSorted, toReversed and with return a new array, sort and reverse change the existing one.
6. Copy with spread. This is flat: inner objects are still shared. structuredClone copies deeply.
7. Map and Set if keys are not texts, or if there are many changes.

Numbers:
8. There is only one normal type, a double. 0.1 + 0.2 is not 0.3. Money therefore in cents.
9. Whole numbers are exact up to 9,007,199,254,740,991. Larger ids, for example a long from Java, arrive wrong. Send them as text.

Modules:
10. export and import. One file, one task.
11. Modules always run in strict mode, and each only once.

Errors:
12. throw new Error('text', { cause: error }), and only catch what you can deal with.

## DIAGRAM Three areas of the language
JavaScript -> Scope and this : who sees what
JavaScript -> Promises : waiting without blocking
JavaScript -> DOM and events : the page
TypeScript -> JavaScript : adds types
DOM and events -> Promises : click starts a request

## TEXT Level 3: Advanced
Types belong to values and not to variables. typeof null gives "object", an error from the beginning that can never be corrected. Array.isArray recognises arrays. NaN is not equal to itself, therefore Number.isNaN.

What counts as false? Exactly these: false, 0, -0, 0n, an empty text, null, undefined, NaN. An empty array and an empty object count as true.

Objects inherit from objects. Each has a prototype, and if a property is missing, the search continues there. class is a more pleasant way of writing it. So methods exist only once, in the prototype. Private fields with # are really private, also at runtime.

Date is a well-known problem: months begin at zero, objects are changeable, there is only one time zone. The successor Temporal corresponds to java.time, with ZonedDateTime, PlainDate and Duration. Chrome and Firefox already have it, Safari did not yet at the end of 2026. Until all your browsers support it, use the polyfill.

Garbage collection cleans up what is no longer reachable. Typical leaks: listeners that were never removed, intervals that keep running, and caches without a limit.

## CODE Production example
Money and large ids from a Java service: typical traps at the border between the two worlds, solved in one place.
```js
const euros = new Intl.NumberFormat('en-IE', { style: 'currency', currency: 'EUR' });

/** The service sends { id: "9007199254740993", priceCents: 1250, start: "2026-12-30T19:00:00Z" } */
export function toShow(json) {
  const missing = ['id', 'priceCents', 'start'].filter(name => json?.[name] === undefined);
  if (missing.length > 0) throw new TypeError(`show: missing ${missing.join(', ')}`);
  if (typeof json.id !== 'string') throw new TypeError('show: id must be text, large numbers lose digits');
  if (!Number.isSafeInteger(json.priceCents)) throw new TypeError('show: priceCents must be a whole number');

  const start = new Date(json.start);
  if (Number.isNaN(start.getTime())) throw new TypeError(`show: invalid start ${json.start}`);

  return Object.freeze({ id: json.id, priceCents: json.priceCents, start });
}

export const priceText = (show, seats) => euros.format((show.priceCents * seats) / 100);

export const startText = (show, timeZone = 'Europe/Berlin') =>
  new Intl.DateTimeFormat('en-GB', { dateStyle: 'medium', timeStyle: 'short', timeZone }).format(show.start);
```

## TABLE Which subtopic answers which question
| Question | Subtopic | Keyword |
| Why is this undefined? | Scope, closures and this | Call decides |
| Why does the log show a promise? | Promises and async/await | await |
| Why does the click do nothing? | DOM and events | Listener, delegation |
| How do I avoid type errors? | TypeScript basics | strict |
| How do I fetch data? | Fetch API and AJAX | response.ok |

## TEXT Level 4: Architect
For anything that lives longer than a week, use TypeScript. The question is no longer whether, but how strictly.

Fewer libraries are needed than before. Grouping, deep copying, formatting dates and numbers, unique ids, and fetching data are part of the platform. Every library that is dropped is one less to update.

JavaScript on the server as well? For a layer that prepares data for the interface, Node is a good choice. The business logic stays where the team is strongest, and for a Java team this is Spring.

## TEXT A design decision
Booking numbers sometimes arrive with the wrong last digit in the browser. In the database they are of type bigint. Option one: BigInt in the browser. Option two: the service sends ids as text. Option three: smaller numbers in the database.

JSON.parse reads numbers as double, before anybody can use BigInt. Option three is a migration with risk. The team chooses option two: one annotation in the Java record, and ids are not used for calculating anyway.

## LIST Common mistakes
- == instead of ===. Unexpected conversion. Three characters.
- sort without a comparison. Numbers as text. (a, b) => a - b.
- || for default values. 0 is lost. ??.
- Money as a decimal number. Rounding errors. Cents.
- Flat copy taken for a deep one. Shared objects. structuredClone.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | == or ===? | Conversion |
| Working | undefined or null? | Not set, deliberately empty |
| Advanced | How does inheritance work? | Prototype chain |
| Architect | What comes from the platform? | Fewer libraries |

## LIST Remember
- const, ===, ??, ?.
- One kind of number, a double.
- Copies are flat.
- Large ids travel as text.
- One thread that never waits.

# Subtopic: JavaScript essentials › Scope, closures and this

# Lesson

## TEXT Big picture
Which variable is meant here, and what is this? In Java, both are clear when compiling. In JavaScript, the first is also decided by the place in the source text, but the second only when calling. Mixing up these two is the reason for one of the best-known error messages: "Cannot read properties of undefined". This lesson explains how names are looked up, how functions remember variables (closures), and the four rules for this. Closures are not an exotic special case: every event handler, every callback and every module uses them. Whoever has understood them also understands how private data are created without a class, and why some memory leaks occur.

## TEXT Level 1: Basics
Think of rooms in a house. Whoever is in the study sees what is in the study, and through the open door also what is in the hall. From the hall, however, you cannot see into the study. If you look for a key, you first look in your own room, then in the hall, then outside.

A closure is a rucksack. When a function leaves the room in which it was created, it takes along the things it needs. The room may have been cleared long ago, but the rucksack still contains them.

And this? It is the word "here". What it means depends on who is saying it, and where.

## TABLE Key terms
| Term | Meaning | Example |
| Scope | Area in which a name applies | Block, function, module |
| Closure | Function with its remembered variables | Counter |
| Hoisting | Declaration takes effect earlier | var, function |
| this | Object of the call | booking.pay() |
| bind | Fixes this permanently | pay.bind(booking) |
| Arrow function | Has no this of its own | () => this.pay() |
| Strict mode | Stricter rules | Always in modules |

## CODE First example
A counter with private data, and the classic way of losing this.
```js
function createCounter(limit) {
  let count = 0;                          // only visible for the functions below
  return {
    add() { if (count < limit) count++; return count; },
    reset() { count = 0; },
  };
}
const seats = createCounter(2);
console.log(seats.add(), seats.add(), seats.add());   // 1 2 2
console.log(seats.count);                              // undefined: not reachable

const booking = {
  film: 'Metropolis',
  show() { return this?.film ?? 'no this'; },
};
const lost = booking.show;
console.log(booking.show());              // Metropolis: called on the object
console.log(lost());                      // no this (in a module: this is undefined)
console.log(booking.show.call({ film: 'Alien' }));    // Alien
console.log(lost.bind(booking)());        // Metropolis
```

## STEPS Level 2: Working knowledge
How a name is found:
1. In the own block, then in each enclosing one, then in the function, the module, and finally globally.
2. The place in the source text decides, not who calls.

What is this? Check in this order:
3. Arrow function? Then as in the surrounding code. The call changes nothing.
4. Called with new? The new object.
5. Called with call, apply or bind? The one stated.
6. Called with a dot? What is in front of the dot.
7. Otherwise undefined, or the global object without strict mode.

Three ways not to lose this when passing on a method:
8. setTimeout(() => booking.show(), 100). Simple and clear.
9. booking.show.bind(booking).
10. In a class, a field with an arrow function: onClick = () => { ... }.

Closures in practice:
11. Settings: a function that returns a prepared function.
12. Private data without a class.
13. Handlers that know which row they belong to.

If you do not need this, do not use it. Functions with parameters are easier to test.

## DIAGRAM How this is found
Call -> Arrow function? : first question
Arrow function? -> Surrounding this : yes
Arrow function? -> With new? : no
With new? -> New object : yes
With new? -> bind or call? : no
bind or call? -> Stated object : yes
bind or call? -> Before the dot : no

## TEXT Level 3: Advanced
A closure remembers the variable and not its value. If it is changed later, the function sees the new value. In a loop with let, each pass has its own variable, which is why callbacks there see the right value.

This also explains stale values in React: a handler remembers the variables of the display in which it was created. If a timer from the first display is still running, it sees the old state. Angular does not have this problem with signals, because the current value is only read when calling.

Memory: as long as a function is reachable, so are the variables it uses. Engines keep a common area for all functions of a scope. If one small handler and one function with a large array were created in the same place, the handler can keep the large array alive. So remove listeners, and do not hold large data next to long-lived functions.

let and const exist from the beginning of the block, but accessing them before the declaration gives a ReferenceError. That is better than var, which quietly returns undefined.

In a class, methods are in the prototype and do not have a fixed this. Fields with arrow functions are created anew for each object, and need more memory with thousands of objects. They also cannot be overridden or called with super.

Private fields with # are a better protection than the convention with an underline: from outside, they are a syntax error.

## CODE Production example
Closures as building blocks: run only once, limit the rate, and undo, all with private state.
```js
/** Runs the function at most once and then always returns the first result. After an error, it may be tried again. */
export function once(fn) {
  let result;
  let done = false;
  return function (...args) {
    if (!done) {
      result = fn.apply(this, args);       // passes this on
      done = true;
    }
    return result;
  };
}

/** At most one call per interval. The clock can be replaced in a test. */
export function throttle(fn, intervalMs, now = () => performance.now()) {
  let last = -Infinity;
  return function (...args) {
    if (now() - last < intervalMs) return undefined;
    last = now();
    return fn.apply(this, args);
  };
}

/** History with undo: nobody outside can change the two lists. */
export function createHistory(initial, limit = 50) {
  let current = initial;
  let past = [];
  return {
    get current() { return current; },
    get canUndo() { return past.length > 0; },
    set(next) { past = [...past, current].slice(-limit); current = next; },
    undo() { if (past.length > 0) { current = past.at(-1); past = past.slice(0, -1); } return current; },
  };
}
```

## TABLE This or that
| Situation | Use | Reason |
| Callback in a method | Arrow function | this stays the same |
| Method of an object | Normal method | this is the object |
| Many objects with behaviour | class | Methods only once |
| One object with secrets | Closure | Truly private |
| Only calculating | Function with parameters | No this at all |

## TEXT Level 4: Architect
Decide on one style. Many teams do without this almost entirely: modules with functions, and data as simple objects. Others use classes, as Angular demands. Both are fine, but a mixture in the same file is confusing.

Global state in a module is convenient, and shared by all: on the server, by all requests of all users. With server-side rendering, this has already led to foreign data being displayed. So create state per request.

Linter rules such as no-this-before-super, prefer-const, no-var and unbound-method prevent the classic errors of this lesson.

## TEXT A design decision
A team has a helper with the currently logged-in user in a module variable. In the browser this works. Now pages are to be rendered on the server. Option one: leave it. Option two: pass the user as a parameter everywhere. Option three: an object per request, provided through the injection of the framework.

With option one, two simultaneous requests would see the same user. Option two runs through 60 functions. The team chooses option three, and a linter rule now forbids changeable variables at module level.

## LIST Common mistakes
- Method passed on as a callback. this is lost. Arrow function.
- Arrow function as a method. Wrong this. Normal method.
- var in a loop. All see the last value. let.
- Listener never removed. Memory grows. AbortSignal.
- State in the module on the server. Mixed users. Per request.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a closure? | Function remembers variables |
| Working | What determines this? | The call, four rules |
| Advanced | When does a closure leak? | Long-lived, large data |
| Architect | Is module state dangerous? | Server, all users |

## LIST Remember
- Names by place, this by call.
- Closures remember variables, not values.
- Arrow functions have no this of their own.
- const and let, never var.
- Without this it is often simpler.

# Subtopic: JavaScript essentials › Promises and async/await

# Lesson

## TEXT Big picture
A request to the server takes 80 milliseconds. In Java, a thread waits during this time. The browser has only one thread for the page, and if it waited, everything would be frozen. That is why every slow operation in JavaScript returns immediately, with a promise: the result will come later. With async and await, this can be written almost like normal code. Almost, because the differences are exactly where the errors arise: a forgotten await, errors that disappear, requests that run one after the other although they could run at the same time. This lesson shows how the event loop works, which rules follow from it, and patterns for concurrency, timeouts and cancelling that are needed in every application.

## TEXT Level 1: Basics
You order in a restaurant with a pager. You do not stand at the counter, but sit down, talk, and read. When the pager buzzes, you collect the food. The pager is the promise: it is in one of three states, still waiting, ready, or "sorry, sold out".

There is only one waiter. They never stand at the kitchen door. They take the next order, and when a dish is ready, they bring it as soon as their hands are free. If a guest talks to them for half an hour, everybody else waits. That is the long calculation that freezes the page.

## TABLE Key terms
| Term | Meaning | Compared with Java |
| Promise | Result that comes later | CompletableFuture |
| pending | Not finished yet | isDone is false |
| fulfilled, rejected | Success, error | Completed, exceptionally |
| await | Continue when ready | join, but without blocking |
| Event loop | Takes one task after the other | An executor with one thread |
| Microtask | Before the next task | Continuation of a promise |
| AbortController | Cancels | cancel |

## CODE First example
One after the other or at the same time: the difference is measurable.
```js
const wait = (ms, value) => new Promise(resolve => setTimeout(resolve, ms, value));
const loadFilm = () => wait(100, 'Metropolis');
const loadSeats = () => wait(100, 42);

async function slow() {
  const film = await loadFilm();                       // 100 ms
  const seats = await loadSeats();                     // another 100 ms
  return `${film}: ${seats}`;
}

async function fast() {
  const [film, seats] = await Promise.all([loadFilm(), loadSeats()]);   // both start immediately
  return `${film}: ${seats}`;
}

for (const load of [slow, fast]) {
  const start = performance.now();
  const text = await load();
  console.log(load.name, text, Math.round((performance.now() - start) / 100) * 100, 'ms');
}
// slow Metropolis: 42 200 ms
// fast Metropolis: 42 100 ms
```

## STEPS Level 2: Working knowledge
Rules:
1. An async function always returns a promise, even if it says return 5.
2. Whoever calls it needs await, or passes the promise on. Never ignore it.
3. Errors: try and catch around the await. A promise without await flies past the catch.
4. finally for "stop loading", which applies in both cases.

Several at the same time:
5. Promise.all: all results, or the first error.
6. Promise.allSettled: all outcomes, whether successful or not.
7. Promise.any: the first success. Promise.race: the first outcome, whichever it is.
8. In a loop: for...of with await for one after the other, map with Promise.all for simultaneously. forEach does not wait.

Limit:
9. AbortSignal.timeout(5000) for a time limit, AbortController for cancelling by the user.
10. Never start 5,000 requests at once. The browser and the service need a limit.

Order when typing in a search field:
11. The answer to "me" may arrive after the one to "metro". So cancel the old request, or ignore its answer.

## DIAGRAM How the event loop works
Script -> Call stack : runs to the end
Call stack -> Microtasks : stack empty
Microtasks -> Picture : all done
Picture -> Next task : one at a time
Next task -> Call stack : timer, click, answer

## TEXT Level 3: Advanced
Two queues. Timers, clicks and network events are tasks: one of them per round. Continuations of promises are microtasks: after each task, all of them are carried out, including those that are added in the meantime. So a chain of promises always comes before setTimeout, even with zero milliseconds. And endless microtasks block the page just as an endless loop does.

await splits a function. Everything up to the first await runs immediately, the rest later as a microtask. In between, other code can run. The state may have changed after an await: is the user still on this page, is the button still valid? A simple check beforehand is not enough. There are no data races as in Java, but there are race conditions.

return or return await? Without try, there is no difference in the result. Within a try, the await is necessary, otherwise the catch in this function does not catch the error.

If two promises are started and awaited one after the other, and the second one fails first, nobody is listening yet. The browser reports an unhandled rejection, and Node ends the process. Promise.all prevents this.

Promise.all does not cancel the others in the event of an error. They keep running, unless they have a common signal.

Long calculations do not become faster through async. They still occupy the one thread. Divide them with setTimeout, or with scheduler.yield() where the browser has it, or move them to a worker.

New since ECMAScript 2025: Promise.try, which starts a function and turns a thrown error into a rejected promise.

## CODE Production example
Many tasks with limited concurrency, results in the original order, and stopping at the first error.
```js
/** Like Promise.all(items.map(fn)), but at most `limit` at the same time. */
export async function mapLimited(items, limit, fn, { signal } = {}) {
  if (!Number.isInteger(limit) || limit < 1) throw new RangeError('limit must be at least 1');
  const results = new Array(items.length);
  const stop = new AbortController();
  const combined = signal ? AbortSignal.any([signal, stop.signal]) : stop.signal;
  let next = 0;

  async function worker() {
    while (next < items.length) {
      combined.throwIfAborted();
      const index = next++;                       // no await in between: no other worker gets it
      results[index] = await fn(items[index], { index, signal: combined });
    }
  }

  try {
    await Promise.all(Array.from({ length: Math.min(limit, items.length) }, worker));
    return results;
  } catch (error) {
    stop.abort(error);                            // the others should not start anything new
    throw error;
  }
}

// const films = await mapLimited(ids, 6, (id, { signal }) => loadFilm(id, signal));
```

## TABLE This or that
| Situation | Use | Reason |
| All parts are necessary | Promise.all | First error ends it |
| Dashboard with independent parts | Promise.allSettled | Show what there is |
| Each step needs the previous one | await in sequence | Order |
| Several values over time | Observable, async iterator | A promise has only one |
| Heavy calculation | Web Worker | Own thread |

## TEXT Level 4: Architect
Decide how errors reach the user, in one place: which are repeated, which are displayed, which are only reported? If every component decides for itself, some errors are shown three times and others never.

Switch on the linter rule no-floating-promises. It finds forgotten awaits, and this is the most frequent error in this area. It needs the types, and therefore some time, but it pays off.

In Angular, promises and observables meet. Observables can be cancelled and deliver several values, promises are simpler. Agree on what services return.

## TEXT A design decision
A page needs film, times, reviews and recommendations. Today it loads one after the other: 1.2 seconds. Option one: Promise.all for everything. Option two: film and times together first, and the rest later, each for itself. Option three: one address in the service that delivers everything.

With option one, a disturbed review service would make the whole page fail. The team chooses option two. The important part is there after 300 milliseconds, and a missing review only leaves out its box. Option three would be worth considering if there were 15 requests.

## LIST Common mistakes
- await forgotten. The error disappears. Linter.
- await in a loop without need. Slow. Promise.all.
- forEach with async. Nobody waits. for...of.
- catch that only logs. The user sees nothing. Display it.
- Old answer overwrites new one. Wrong list. Cancel.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is a promise? | Three states, later |
| Working | How do you load at the same time? | all, allSettled |
| Advanced | Promise or setTimeout first? | Microtasks first |
| Architect | How do you handle errors uniformly? | One place, repeat, display |

## LIST Remember
- One thread, never block it.
- No promise without await or return.
- Start together, wait together.
- After await, the world may have changed.
- Every request needs an end.

# Questions

## CODE_OUTPUT MEDIUM
In which order are the letters printed?
```js
console.log('A');
setTimeout(() => console.log('B'), 0);
Promise.resolve().then(() => console.log('C'));
(async () => {
  console.log('D');
  await null;
  console.log('E');
})();
console.log('F');
```
ANSWER: `A D F C E B`, one per line.
WHY: First, the script runs to the end: A, D (an `async` function runs immediately up to the first `await`) and F. Then come all microtasks in the order in which they were added: C, then the rest after `await`, E. Only after this does the next task come, the timer with B. Zero milliseconds therefore means "as soon as possible, but after everything that is already waiting".

## CODE_OUTPUT HARD
What is printed, and why is it an error in practice?
```js
const wait = ms => new Promise(resolve => setTimeout(resolve, ms));

async function sendAll(names) {
  let sent = 0;
  names.forEach(async name => {
    await wait(10);
    sent++;
  });
  return sent;
}

console.log(await sendAll(['ada', 'grace', 'linus']));
```
ANSWER: `0`. `forEach` ignores the promises returned by the callback. `sendAll` returns before the first one has finished.
WHY: In practice, "all sent" is displayed although nothing has been sent, and errors in the callback become unhandled rejections. Correct one after the other: `for (const name of names) { await wait(10); sent++; }`. Correct simultaneously: `await Promise.all(names.map(async name => { ... }))`. The linter rule `no-misused-promises` finds this pattern.

## MULTIPLE_CHOICE HARD
`load()` returns a promise that is rejected. Which function deals with the error itself and returns `'fallback'`?
```js
const load = () => Promise.reject(new Error('offline'));
async function a() { try { return load(); } catch { return 'fallback'; } }
async function b() { try { return await load(); } catch { return 'fallback'; } }
```
OPTIONS:
( ) Both
( ) Only `a`
(*) Only `b`
( ) Neither of the two
ANSWER: In `a`, the promise is handed on without anybody waiting for it in the `try` block. The block has already been left when the error arises, and the caller receives it.
WHY: Within `try`, `return await` is therefore not superfluous. Outside of it, `return load()` is sufficient. The rule `@typescript-eslint/return-await` in the setting `in-try-catch` checks exactly this.

## THEORY MEDIUM
What is the difference between `Promise.all`, `Promise.allSettled`, `Promise.any` and `Promise.race`? Name one use for each.
ANSWER: `all` waits for all and fails at the first error: film and times, which are both needed. `allSettled` waits for all and reports for each whether it was successful: independent boxes on a dashboard. `any` returns the first success and only fails if all fail (`AggregateError`): several equivalent servers. `race` returns the first outcome, whether success or error: a time limit against a request.
WHY: None of them cancels the others, they keep running in the background. For time limits, `AbortSignal.timeout` is therefore better than `race`, since the request really is ended. With an empty list, `all` is fulfilled immediately, `any` is rejected, and `race` remains pending for ever.

## CODING HARD
Write `retry(fn, { attempts, baseMs, isRetryable, signal })`: it calls `fn` up to `attempts` times, waits longer each time (doubling, with a random component), only repeats errors for which `isRetryable` returns true, and can be cancelled while waiting.
ANSWER: A loop with `try/catch`. After the last attempt or with an error that cannot be repeated, throw it on. While waiting, the signal ends the timer.
WHY: The random component prevents a thousand clients from returning at the same moment. Only repeat what may be repeated: network errors, 502, 503, 429, and only for calls that do no harm if carried out twice (GET, or POST with an idempotency key). Without cancelling while waiting, a request would still be sent after the user has left the page.
EXAMPLE:
```js
export async function retry(fn, { attempts = 3, baseMs = 200, isRetryable = () => true, signal, random = Math.random } = {}) {
  for (let attempt = 1; ; attempt++) {
    signal?.throwIfAborted();
    try {
      return await fn(attempt);
    } catch (error) {
      if (attempt >= attempts || signal?.aborted || !isRetryable(error)) throw error;
      const longest = baseMs * 2 ** (attempt - 1);
      await pause(longest / 2 + random() * longest / 2, signal);
    }
  }
}

function pause(ms, signal) {
  return new Promise((resolve, reject) => {
    const cancel = () => { clearTimeout(timer); reject(signal.reason); };
    const timer = setTimeout(() => { signal?.removeEventListener('abort', cancel); resolve(); }, ms);
    signal?.addEventListener('abort', cancel, { once: true });
  });
}
```

## SCENARIO MEDIUM
In a search field, the wrong results are sometimes displayed: the user has typed "metropolis", but sees the hits for "met". How does this happen, and how do you solve it?
ANSWER: The answers do not arrive in the order in which the requests were sent. The one for "met" had more hits, took longer, and overwrote the newer one.
- Cancel the previous request with every new one: keep an `AbortController`, call `abort()`, create a new one, and pass its `signal` to `fetch`. Ignore the `AbortError` when catching.
- As an additional safeguard, before displaying, check whether the answer still belongs to the current text.
- Wait until there has been a pause of about 250 milliseconds when typing (debounce). This saves requests, but does not solve the problem on its own.
- With RxJS in Angular: `debounceTime(250)`, `distinctUntilChanged()`, `switchMap(...)`. `switchMap` cancels the previous one. `mergeMap` would have exactly this error.
- Test: a fake service in which the first answer comes later than the second.
WHY: It is a race condition, although there is only one thread. After every `await`, the state may have changed. On a fast developer computer, it hardly ever occurs, so reproduce it with a slowed-down network in the developer tools.

## MULTIPLE_CHOICE MEDIUM
A function calculates statistics for 400 milliseconds. A colleague makes it `async`, "so that the page does not freeze". What happens?
OPTIONS:
( ) It runs in a second thread, the page remains usable
( ) It runs faster, because the browser uses several cores
( ) The browser automatically interrupts it for clicks
(*) The page still freezes, as `async` alone does not move the calculation anywhere
ANSWER: `async` only changes the form of the result. The calculation still occupies the one thread of the page.
WHY: `async` helps when waiting for something that happens elsewhere, such as the network. For calculations there are two ways: move them to a Web Worker, which has its own thread, or divide them into pieces and give the browser a chance in between (`setTimeout`, or `await scheduler.yield()` where the browser has it). Often the best way is a third: let the service calculate it.

# Subtopic: JavaScript essentials › DOM and events

# Lesson

## TEXT Big picture
The DOM is the page as a tree of objects. JavaScript can search in it, change it and listen to what the user does. Frameworks do most of this for you, but every directive, every test and every search for an error leads back to it. This lesson shows how to find and change elements safely, how an event moves through the tree and why this saves you hundreds of listeners, which changes are expensive, and how to observe the page without constantly measuring. Whoever has understood this can build small things without a framework, and knows what the framework is doing in larger ones.

## TEXT Level 1: Basics
Think of a family tree on a wall. Each card hangs below its parent card. You can look for a card, add one, or move one together with everything below it.

If somebody taps on a card at the very bottom, you can hear it on every card above, up to the top. So one person listening at the top is enough: they ask "which card was it?" and do not need an ear at each card. This is how events work in the browser.

## TABLE Key terms
| Term | Meaning | Example |
| Node, element | Part of the tree | li, text |
| querySelector | Searches with a CSS selector | '.film' |
| Event | Something has happened | click, input |
| Bubbling | Rises to the top | From button to body |
| Delegation | One listener for many | closest('button') |
| preventDefault | Default behaviour off | Do not submit |
| dataset | Own data on the element | data-id |

## CODE First example
A list with one listener for all buttons, even for those that are added later. Texts are inserted as text, and never as HTML.
```js
const list = document.querySelector('#bookings');

function addBooking({ id, film }) {
  const item = document.createElement('li');
  item.dataset.id = id;

  const button = document.createElement('button');
  button.type = 'button';
  button.textContent = 'Cancel';

  item.append(`${film} `, button);        // a string becomes text, never HTML
  list.append(item);
}

list.addEventListener('click', event => {
  const button = event.target.closest('button');
  if (!button) return;                    // clicked next to it
  const item = button.closest('li');
  console.log('cancel', item.dataset.id);
  item.remove();
});

addBooking({ id: 1, film: 'Metropolis' });
addBooking({ id: 2, film: '<img src=x onerror=alert(1)>' });     // is displayed as text
```

## STEPS Level 2: Working knowledge
Find:
1. querySelector returns the first or null, querySelectorAll all of them, as a fixed list.
2. closest searches upwards, matches checks the element itself.

Change:
3. textContent for text. classList.add, remove, toggle for appearance. Properties such as disabled directly.
4. append, before, replaceWith, replaceChildren, remove.
5. Copy a template element for repeated structures.

Listen:
6. addEventListener with an options object: once, passive, capture, signal.
7. preventDefault prevents the default behaviour, stopPropagation prevents rising. You need the second one very rarely, and it often breaks other things.
8. For forms, listen to submit on the form and not to a click on the button. Otherwise the Enter key does not work.
9. input with each change, change when leaving the field.

Clean up:
10. Pass a signal: addEventListener('click', handler, { signal }). One abort() removes all of them.

When does the script run?
11. With type="module" or defer, the page has been completely read. Without these, the elements may not exist yet.

## DIAGRAM The way of a click
Click -> document : capture, downwards
document -> List : downwards
List -> Button : target
Button -> List handler : bubbling, upwards
List handler -> closest : which row?
closest -> Row : remove

## TEXT Level 3: Advanced
Attribute or property? The attribute value of a field is the initial value from the HTML, the property value is what is in it now. That is why the attribute does not change when typing.

Reading and writing alternately is expensive. If you change a style and then ask for offsetHeight, the browser has to calculate the layout immediately, in order to give the right answer. In a loop with a thousand rows, this happens a thousand times (layout thrashing). So first read everything, then write everything.

Animations: transform and opacity do not need any new layout, whereas width, top and margin do. requestAnimationFrame executes something directly before the next picture.

Observers replace constant measuring. IntersectionObserver reports when something becomes visible, ResizeObserver when a size changes, MutationObserver when the tree changes. A scroll listener with getBoundingClientRect is almost always the worse solution.

Thousands of rows: content-visibility: auto lets the browser skip the calculation of invisible areas. For tens of thousands, only create the visible ones (virtual scrolling).

Not all events bubble: focus and blur do not, focusin and focusout do. In web components, events from the inside are only visible outside if they are composed.

event.isTrusted tells whether a person clicked or a script did. It is no security feature, since the whole browser is under the user's control.

## CODE Production example
A small component without a framework: loads more films when the end of the list becomes visible, and cleans up completely after itself.
```js
export function infiniteList(list, loadPage, renderItem) {
  const lifetime = new AbortController();
  const sentinel = document.createElement('div');           // stands directly below the list
  sentinel.setAttribute('role', 'status');
  list.after(sentinel);

  let page = 0;
  let loading = false;

  async function loadMore() {
    if (loading || lifetime.signal.aborted) return;
    loading = true;
    sentinel.textContent = 'Loading more films';
    try {
      const { items, last } = await loadPage(page, lifetime.signal);
      if (lifetime.signal.aborted) return;                  // the page was left in the meantime
      list.append(...items.map(renderItem));                // one change instead of twenty
      page++;
      sentinel.textContent = '';
      if (last) observer.disconnect();
      else { observer.unobserve(sentinel); observer.observe(sentinel); }   // still visible? then load again
    } catch {
      if (lifetime.signal.aborted) return;
      const retry = document.createElement('button');
      retry.type = 'button';
      retry.textContent = 'Could not load. Try again';
      retry.addEventListener('click', loadMore, { signal: lifetime.signal });
      sentinel.replaceChildren(retry);
    } finally {
      loading = false;
    }
  }

  const observer = new IntersectionObserver(entries => {
    if (entries.some(entry => entry.isIntersecting)) loadMore();
  }, { rootMargin: '300px' });
  observer.observe(sentinel);

  return function destroy() {
    lifetime.abort();
    observer.disconnect();
    sentinel.remove();
  };
}
```

## TABLE This or that
| Situation | Use | Reason |
| Many similar buttons | Delegation | One listener, also for new ones |
| Becomes visible? | IntersectionObserver | No measuring when scrolling |
| Text from users | textContent | No HTML |
| Many listeners to clean up | AbortSignal | One call |
| Large interface with state | Framework | Display follows the state |

## TEXT Level 4: Architect
In a framework application, direct access to the DOM is the exception: focus, measuring, foreign libraries. Put it in a directive or a component, so that there are few places. In Angular, the abstraction also has to work on the server, where there is no DOM.

When does it pay to do without a framework? For a widget on foreign pages, where every kilobyte counts, or for pages from the server with a little behaviour. Custom elements are a good form for this, since they work everywhere.

Endless scrolling is convenient for amusement and annoying for work: the footer is unreachable, and "back" loses the place. Often a button "Show more" is the better solution.

## TEXT A design decision
A table with 5,000 bookings reacts sluggishly. Each row has four listeners, and everything is drawn at once. Option one: pages with 50 rows. Option two: virtual scrolling. Option three: delegation and content-visibility.

Measuring shows: creating the rows takes the longest. The employees search and rarely scroll. The team chooses option one, with a search in the service. Virtual scrolling would have broken searching in the browser with Ctrl+F, and would have been considerably more complex.

## LIST Common mistakes
- innerHTML with foreign text. Script injection. textContent.
- A listener per row. Slow, forgotten for new ones. Delegation.
- Reading and writing alternately. Sluggish. Separate.
- click instead of submit. Enter does nothing. submit.
- stopPropagation everywhere. Menus do not close. Check the target.

## TABLE In the interview
| Level | Typical question | A strong answer contains |
| Basic | What is the DOM? | Tree of objects |
| Working | What is delegation? | Bubbling, closest |
| Advanced | What is layout thrashing? | Read, write, separate |
| Architect | When without a framework? | Widget, server pages |

## LIST Remember
- One listener at the top is enough.
- Text as text, never as HTML.
- First read, then write.
- Observe instead of measuring.
- Whoever listens must also stop.
