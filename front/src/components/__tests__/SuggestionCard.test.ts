import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import SuggestionCard from '../SuggestionCard.vue'
import { TestUtils } from '@/test/test-utils'

describe('SuggestionCard', () => {
  it('should render suggestion information correctly', () => {
    const mockSuggestion = TestUtils.createMockSuggestion({
      name: 'Test Suggestion',
      location: 'Test Location'
    })

    const wrapper = mount(SuggestionCard, {
      props: {
        suggestion: mockSuggestion
      }
    })

    expect(wrapper.text()).toContain('Test Suggestion')
  })

  it('should emit add-to-program event when button is clicked', async () => {
    const mockSuggestion = TestUtils.createMockSuggestion()
    const wrapper = mount(SuggestionCard, {
      props: {
        suggestion: mockSuggestion
      }
    })

    const addButton = wrapper.find('.btn-success')
    await addButton.trigger('click')

    expect(wrapper.emitted('add-to-program')).toBeTruthy()
    expect(wrapper.emitted('add-to-program')).toHaveLength(1)
  })

  it('should display correct button text', () => {
    const mockSuggestion = TestUtils.createMockSuggestion()
    const wrapper = mount(SuggestionCard, {
      props: {
        suggestion: mockSuggestion
      }
    })

    const addButton = wrapper.find('.btn-success')
    expect(addButton.text()).toContain('Ajouter au programme')
  })

  it('should have correct CSS classes', () => {
    const mockSuggestion = TestUtils.createMockSuggestion()
    const wrapper = mount(SuggestionCard, {
      props: {
        suggestion: mockSuggestion
      }
    })

    const card = wrapper.find('.card')
    expect(card.exists()).toBe(true)
    expect(card.classes()).toContain('h-100')

    const cardBody = wrapper.find('.card-body')
    expect(cardBody.exists()).toBe(true)
    expect(cardBody.classes()).toContain('text-center')
    expect(cardBody.classes()).toContain('d-flex')
    expect(cardBody.classes()).toContain('flex-column')
  })

/*  it('should display info link', () => {
    const mockSuggestion = TestUtils.createMockSuggestion()
    const wrapper = mount(SuggestionCard, {
      props: {
        suggestion: mockSuggestion
      }
    })

    const infoLink = wrapper.find('a.text-primary')
    expect(infoLink.exists()).toBe(true)
    expect(infoLink.text()).toContain('info en plus')
  })*/
})
